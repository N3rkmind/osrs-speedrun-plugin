package com.osrsspeedrun;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/**
 * The timer page of a speedrun. During a run it is the list of the splits, then the one being done in large, until another one is clicked.
 * Otherwise the complete runs come first, and a split is shown in large only once it is clicked.
 * With many splits the list has groups of them, which a click opens.
 */
class FocusView extends JComponent
{
	private static final int GAP = 8;
	/** A graph and the total under it share a card. */
	private static final int TOTALS_HEIGHT = HistoryPainter.HEIGHT + FocusPainter.TOTAL_HEIGHT;

	private SplitsView shown = SplitsView.EMPTY;
	private List<PanelLine> lines = List.of();
	private PanelLine selected;
	/** The position of the first split of the open group, or null. */
	private Integer opened;
	/** The position of the first split of the room that opened by itself, or null. */
	private Integer room;

	// What was being done when the view was last shown, or null.
	private PanelLine current;

	/** Where the mouse is, or null if it is not over this. */
	private Point pointer;

	/**
	 * @param onRemove gets the run whose time is right-clicked
	 */
	FocusView(Consumer<List<Split>> onRemove)
	{
		MouseAdapter mouse = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isRightMouseButton(e))
				{
					List<Split> run = runAt(e.getPoint());
					if (run != null && canRemove(shown))
					{
						onRemove.accept(run);
					}
					return;
				}
				PanelLine line = lineAt(e.getY());
				if (line != null)
				{
					click(line);
				}
			}

			@Override
			public void mouseMoved(MouseEvent e)
			{
				PanelLine line = lineAt(e.getY());
				boolean removable = canRemove(shown) && runAt(e.getPoint()) != null;
				setToolTipText(line != null ? describe(line) : removable ? "Right-click to remove this run" : null);
				setCursor(Cursor.getPredefinedCursor(line == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
				pointer = e.getPoint();
				repaint();
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				pointer = null;
				repaint();
			}
		};
		addMouseListener(mouse);
		addMouseMotionListener(mouse);
	}

	/** Whether a finished run can be taken back now. Not while another is timed against it, unless laps leave no break for it. */
	static boolean canRemove(SplitsView view)
	{
		return !view.getHistory().isEmpty() && (view.getPhase() != Run.Phase.RUNNING || view.getRoute().isLap());
	}

	private SplitHistory getRuns()
	{
		return SplitHistory.ofRuns(shown.getHistory(), shown.getPersonalBestSplits());
	}

	private SplitHistory getTimes(PanelLine line)
	{
		return SplitHistory.of(line::timeOf, shown.getHistory(), shown.getPersonalBestSplits());
	}

	/** Where the graph of the split shown in large is. */
	private int getSplitGraphTop()
	{
		return getListTop() + FocusPainter.listHeight(lines.size()) + GAP + FocusPainter.HERO_HEIGHT + GAP;
	}

	/** The run whose time in a graph is at this point, or null. */
	@Nullable
	private List<Split> runAt(Point point)
	{
		if (!isRunning())
		{
			SplitHistory runs = getRuns();
			int position = HistoryPainter.pointAt(runs, point.x, point.y, getWidth());
			if (position >= 0)
			{
				return runs.getRuns().get(position);
			}
		}
		PanelLine focus = getFocus();
		if (focus == null)
		{
			return null;
		}
		SplitHistory times = getTimes(focus);
		int position = HistoryPainter.pointAt(times, point.x, point.y - getSplitGraphTop(), getWidth());
		return position < 0 ? null : times.getRuns().get(position);
	}

	/** The position of the time under the mouse in a graph with this top, or -1. */
	private int getHovered(SplitHistory history, int top)
	{
		return pointer == null ? -1 : HistoryPainter.pointAt(history, pointer.x, pointer.y - top, getWidth());
	}

	private void click(PanelLine line)
	{
		boolean close = line.isGroup() ? line.isOpen() : line.isSame(selected);
		if (line.isGroup())
		{
			opened = close ? null : Integer.valueOf(line.getGroup().getFrom());
			lines = PanelLine.build(shown, opened);
		}
		selected = close && !isRunning() ? null : line;
		revalidate();
		repaint();
	}

	private static String describe(PanelLine line)
	{
		if (line.isGroup())
		{
			return line.getName() + ": click to " + (line.isOpen() ? "hide" : "see") + " its splits";
		}
		return line.getName() + ", until: " + line.getRow().getEnd();
	}

	void show(SplitsView view)
	{
		if (!shown.getRoute().equals(view.getRoute()))
		{
			selected = null;
			opened = null;
			room = null;
			current = null;
		}
		boolean started = view.getPhase() == Run.Phase.RUNNING;
		if (isRunning() && !started)
		{
			selected = null;
			opened = room == null ? opened : null;
			room = null;
		}
		openRoom(view);
		List<PanelLine> next = PanelLine.build(view, opened);
		if (lines.size() != next.size() || isRunning() != started || !shown.getRoute().equals(view.getRoute()))
		{
			revalidate();
		}
		shown = view;
		lines = next;

		// The splits of a group follow each other too fast to show each in large, so the group is what is being done.
		// Those of a room do not.
		PanelLine now = lines.stream()
			.filter(line -> line.isCurrent() && !(line.isGroup() && line.isOpen() && line.getGroup().isRoom()))
			.findFirst().orElse(null);
		// Only when it changes, so that a click on another one is respected until then.
		if (now != null && !now.isSame(current) && view.isOpenCurrentSplit())
		{
			selected = now;
		}
		current = now;
		repaint();
	}

	/** Opens the room the player comes to. Only once, so that a click can close it. */
	private void openRoom(SplitsView view)
	{
		if (!view.isOpenCurrentSplit())
		{
			return;
		}
		view.getGroups().stream()
			.filter(group -> group.isRoom() && group.isCurrent())
			.map(SplitGroup::getFrom)
			.filter(from -> !from.equals(room))
			.findFirst()
			.ifPresent(from ->
			{
				room = from;
				opened = from;
			});
	}

	private boolean isRunning()
	{
		return shown.getPhase() == Run.Phase.RUNNING;
	}

	private int getListTop()
	{
		return isRunning() ? 0 : TOTALS_HEIGHT + GAP;
	}

	/**
	 * What is shown in large, or null if nothing is.
	 */
	@Nullable
	private PanelLine getFocus()
	{
		return lines.stream().filter(line -> line.isSame(selected)).findFirst().orElse(isRunning() && !lines.isEmpty() ? lines.get(0) : null);
	}

	@Nullable
	private PanelLine lineAt(int y)
	{
		int index = FocusPainter.rowAt(y - getListTop(), lines.size());
		return index < 0 ? null : lines.get(index);
	}

	@Override
	public Dimension getPreferredSize()
	{
		int height = FocusPainter.listHeight(lines.size()) + TOTALS_HEIGHT + GAP;
		if (getFocus() != null)
		{
			height += FocusPainter.HERO_HEIGHT + GAP + (isRunning() ? 0 : HistoryPainter.HEIGHT + GAP);
		}
		return new Dimension(0, height);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		if (lines.isEmpty())
		{
			return;
		}
		Graphics2D graphics = (Graphics2D) g.create();
		PanelLine focus = getFocus();
		if (!isRunning())
		{
			SplitHistory runs = getRuns();
			Stone.paintCard(graphics, 0, 0, getWidth(), TOTALS_HEIGHT);
			HistoryPainter.paintRuns(graphics, runs, shown.getFormat(), getWidth(), getHovered(runs, 0));
			graphics.translate(0, HistoryPainter.HEIGHT);
			paintTotal(graphics);
		}

		FocusPainter.paintList(graphics, shown, lines, focus, getWidth());
		graphics.translate(0, FocusPainter.listHeight(lines.size()) + GAP);
		if (focus != null)
		{
			SplitHistory history = getTimes(focus);
			FocusPainter.paintHero(graphics, shown, focus, history, getWidth());
			graphics.translate(0, FocusPainter.HERO_HEIGHT + GAP);
			Stone.paintCard(graphics, 0, 0, getWidth(), isRunning() ? TOTALS_HEIGHT : HistoryPainter.HEIGHT);
			HistoryPainter.paintSplit(graphics, history, shown.getFormat(), getWidth(), getHovered(history, getSplitGraphTop()));
			graphics.translate(0, HistoryPainter.HEIGHT);
		}
		if (isRunning())
		{
			paintTotal(graphics);
		}
		graphics.dispose();
	}

	private void paintTotal(Graphics2D graphics)
	{
		FocusPainter.paintTotal(graphics, shown, getWidth());
		graphics.translate(0, FocusPainter.TOTAL_HEIGHT + GAP);
	}
}
