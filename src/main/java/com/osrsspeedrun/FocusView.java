package com.osrsspeedrun;

import java.awt.Color;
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
 * The timer page of a speedrun: one split in large, with the others in a strip above it.
 * During a run it is the split being done, until another one is clicked.
 */
class FocusView extends JComponent
{
	private static final int COLUMNS = 4;
	private static final int GAP = 5;
	private static final int CHIP_HEIGHT = 44;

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
				SplitRow row = rowAt(e.getX(), e.getY());
				if (row != null)
				{
					selected = row.getStep();
					repaint();
				}
			}

			@Override
			public void mouseMoved(MouseEvent e)
			{
				SplitRow row = rowAt(e.getX(), e.getY());
				setToolTipText(row == null ? null : row.getStep().getName());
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
		if (shown.getRows().size() != view.getRows().size())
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

	private int getChipsHeight()
	{
		int lines = (shown.getRows().size() + COLUMNS - 1) / COLUMNS;
		return lines * (CHIP_HEIGHT + GAP) + 3;
	}

	private int getChipWidth()
	{
		return (getWidth() - (COLUMNS - 1) * GAP) / COLUMNS;
	}

	@Nullable
	private SplitRow rowAt(int x, int y)
	{
		int column = x / (getChipWidth() + GAP);
		int index = y / (CHIP_HEIGHT + GAP) * COLUMNS + column;
		return column < COLUMNS && index < shown.getRows().size() ? shown.getRows().get(index) : null;
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(0, getChipsHeight() + FocusPainter.HERO_HEIGHT + HistoryPainter.HEIGHT + FocusPainter.TOTAL_HEIGHT + 2 * 8);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		List<SplitRow> rows = shown.getRows();
		if (rows.isEmpty())
		{
			return;
		}
		SplitRow focus = rows.stream().filter(row -> row.getStep().equals(selected)).findFirst().orElse(rows.get(0));
		Graphics2D graphics = (Graphics2D) g.create();
		for (int i = 0; i < rows.size(); i++)
		{
			SplitRow row = rows.get(i);
			int x = i % COLUMNS * (getChipWidth() + GAP);
			int y = i / COLUMNS * (CHIP_HEIGHT + GAP);
			Color accent = FocusPainter.getAccent(shown.getRoute(), row.getStep());
			FocusPainter.paintChip(graphics.create(x, y, getChipWidth(), CHIP_HEIGHT), shown, row, accent, row == focus, getChipWidth(), CHIP_HEIGHT);
		}

		graphics.translate(0, getChipsHeight());
		SplitHistory history = SplitHistory.of(focus.getStep(), shown.getHistory(), shown.getPersonalBestSplits());
		FocusPainter.paintHero(graphics, shown, focus, history, getWidth());
		graphics.translate(0, FocusPainter.HERO_HEIGHT + 8);
		HistoryPainter.paint(graphics, history, shown.getFormat(), getWidth());
		graphics.translate(0, HistoryPainter.HEIGHT + 8);
		FocusPainter.paintTotal(graphics, shown, getWidth());
		graphics.dispose();
	}
}
