package com.osrsspeedrun;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumSet;
import java.util.Set;
import javax.swing.JComponent;

/**
 * The timer in the side panel. It shows the last runs of the split being done, or of the one that was clicked.
 */
class TimerView extends JComponent
{
	private SplitsView shown = SplitsView.EMPTY;

	// The step whose last runs are shown, or null.
	private Step selected;

	// The step being done when the view was last shown, or null.
	private Step current;

	TimerView()
	{
		MouseAdapter mouse = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				Step step = SplitsPainter.stepAt(shown, e.getY());
				if (step != null)
				{
					selected = step.equals(selected) ? null : step;
					revalidate();
					repaint();
				}
			}

			@Override
			public void mouseMoved(MouseEvent e)
			{
				boolean onSplit = SplitsPainter.stepAt(shown, e.getY()) != null;
				setCursor(Cursor.getPredefinedCursor(onSplit ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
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
			revalidate();
		}
		else if (shown.getRows().size() != view.getRows().size() || !shown.getLook().equals(view.getLook()))
		{
			revalidate();
		}
		shown = view;

		Step next = view.getRows().stream().filter(SplitRow::isCurrent).map(SplitRow::getStep).findFirst().orElse(null);
		// Only when the split changes, so that a click on another one is respected until then.
		if (next != null && !next.equals(current) && view.isOpenCurrentSplit())
		{
			selected = next;
			revalidate();
		}
		current = next;
		repaint();
	}

	private Set<Section> getSections()
	{
		// Here the splits are also buttons, so they are always shown.
		Set<Section> sections = EnumSet.of(Section.TITLE, Section.SPLITS);
		sections.addAll(shown.getLook().getSections());
		return sections;
	}

	@Override
	public Dimension getPreferredSize()
	{
		int history = selected == null ? HistoryPainter.HINT_HEIGHT : HistoryPainter.HEIGHT;
		return new Dimension(0, SplitsPainter.height(shown, getSections()) + history);
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D copy = (Graphics2D) graphics.create();
		SplitsPainter.paint(copy, shown, getWidth(), getSections());
		copy.translate(0, SplitsPainter.height(shown, getSections()));
		if (selected == null)
		{
			HistoryPainter.paintHint(copy, getWidth());
		}
		else
		{
			SplitHistory history = SplitHistory.of(selected, shown.getHistory(), shown.getPersonalBestSplits());
			HistoryPainter.paint(copy, selected, history, shown, selected.equals(current), getWidth());
		}
		copy.dispose();
	}
}
