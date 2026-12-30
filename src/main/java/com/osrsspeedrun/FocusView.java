package com.osrsspeedrun;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.annotation.Nullable;
import javax.swing.JComponent;

/**
 * The timer page of a speedrun. During a run it is the list of the splits, then the one being done in large, until another one is clicked.
 * Otherwise the complete runs come first, and a split is shown in large only once it is clicked.
 */
class FocusView extends JComponent
{
	private static final int GAP = 8;

	private SplitsView shown = SplitsView.EMPTY;
	private Step selected;

	// The step being done when the view was last shown, or null.
	private Step current;

	FocusView()
	{
		MouseAdapter mouse = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				SplitRow row = rowAt(e.getY());
				if (row != null)
				{
					boolean close = !isRunning() && row.getStep().equals(selected);
					selected = close ? null : row.getStep();
					revalidate();
					repaint();
				}
			}

			@Override
			public void mouseMoved(MouseEvent e)
			{
				SplitRow row = rowAt(e.getY());
				setToolTipText(row == null ? null : row.getName() + ", until: " + row.getStep().getName());
				setCursor(Cursor.getPredefinedCursor(row == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
			}
		};
		addMouseListener(mouse);
		addMouseMotionListener(mouse);
	}

	void show(SplitsView view)
	{
		if (!shown.getRoute().equals(view.getRoute()))
		{
			selected = null;
			current = null;
		}
		boolean started = view.getPhase() == Run.Phase.RUNNING;
		if (isRunning() && !started)
		{
			selected = null;
		}
		if (shown.getRows().size() != view.getRows().size() || isRunning() != started || !shown.getRoute().equals(view.getRoute()))
		{
			revalidate();
		}
		shown = view;

		Step next = view.getRows().stream().filter(SplitRow::isCurrent).map(SplitRow::getStep).findFirst().orElse(null);
		// Only when the split changes, so that a click on another one is respected until then.
		if (next != null && !next.equals(current) && view.isOpenCurrentSplit())
		{
			selected = next;
		}
		current = next;
		repaint();
	}

	private boolean isRunning()
	{
		return shown.getPhase() == Run.Phase.RUNNING;
	}

	private int getListTop()
	{
		return isRunning() ? 0 : HistoryPainter.HEIGHT + GAP + FocusPainter.TOTAL_HEIGHT + GAP;
	}

	/**
	 * The split shown in large, or null if none is.
	 */
	@Nullable
	private SplitRow getFocus()
	{
		List<SplitRow> rows = shown.getRows();
		return rows.stream().filter(row -> row.getStep().equals(selected)).findFirst().orElse(isRunning() && !rows.isEmpty() ? rows.get(0) : null);
	}

	@Nullable
	private SplitRow rowAt(int y)
	{
		int index = FocusPainter.rowAt(y - getListTop(), shown.getRows().size());
		return index < 0 ? null : shown.getRows().get(index);
	}

	@Override
	public Dimension getPreferredSize()
	{
		int height = FocusPainter.listHeight(shown.getRows().size()) + HistoryPainter.HEIGHT + GAP + FocusPainter.TOTAL_HEIGHT + GAP;
		if (getFocus() != null)
		{
			height += FocusPainter.HERO_HEIGHT + GAP + (isRunning() ? 0 : HistoryPainter.HEIGHT + GAP);
		}
		return new Dimension(0, height);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		if (shown.getRows().isEmpty())
		{
			return;
		}
		Graphics2D graphics = (Graphics2D) g.create();
		SplitRow focus = getFocus();
		if (!isRunning())
		{
			SplitHistory runs = SplitHistory.ofRuns(shown.getHistory(), shown.getPersonalBestSplits());
			HistoryPainter.paintRuns(graphics, runs, shown.getFormat(), getWidth());
			graphics.translate(0, HistoryPainter.HEIGHT + GAP);
			paintTotal(graphics);
		}

		FocusPainter.paintList(graphics, shown, focus, getWidth());
		graphics.translate(0, FocusPainter.listHeight(shown.getRows().size()) + GAP);
		if (focus != null)
		{
			SplitHistory history = SplitHistory.of(focus.getStep(), shown.getHistory(), shown.getPersonalBestSplits());
			FocusPainter.paintHero(graphics, shown, focus, history, getWidth());
			graphics.translate(0, FocusPainter.HERO_HEIGHT + GAP);
			HistoryPainter.paintSplit(graphics, history, shown.getFormat(), getWidth());
			graphics.translate(0, HistoryPainter.HEIGHT + GAP);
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
