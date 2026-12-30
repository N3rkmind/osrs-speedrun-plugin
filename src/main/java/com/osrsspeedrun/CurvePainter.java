package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws how long each split took, over the faint curve of the run it is compared with. Higher is faster.
 */
@UtilityClass
class CurvePainter
{
	static final int HEIGHT = 112;

	private static final int TOP = 34;
	private static final int BOTTOM = HEIGHT - 18;
	private static final int LEFT = 16;
	private static final int RIGHT = 34;
	private static final int GHOST_ALPHA = 150;

	static void paint(Graphics2D graphics, SplitsView view, int width)
	{
		graphics.setColor(SplitsPainter.BACKGROUND);
		graphics.fillRect(0, 0, width, HEIGHT);
		graphics.setColor(SplitsPainter.SEPARATOR);
		graphics.drawLine(0, 0, width - 1, 0);
		graphics.setFont(FontManager.getRunescapeSmallFont());

		List<Split> ghost = view.getComparison();
		if (ghost.isEmpty())
		{
			SplitsPainter.drawCentered(graphics, "Finish a run to see the graph", width, HEIGHT);
			return;
		}

		List<Split> splits = view.getSplits();
		boolean running = view.getPhase() == Run.Phase.RUNNING && splits.size() < ghost.size();
		int live = view.getTicks() - view.getSplitStart();
		int fastest = Integer.MAX_VALUE;
		int slowest = running ? live : 0;
		for (List<Split> run : List.of(ghost, splits))
		{
			for (int i = 0; i < run.size(); i++)
			{
				Integer segment = SplitRows.segment(run, i);
				if (segment != null)
				{
					fastest = Math.min(fastest, segment);
					slowest = Math.max(slowest, segment);
				}
			}
		}

		int count = view.getRows().size();
		int[] x = new int[count];
		for (int i = 0; i < count; i++)
		{
			x[i] = count == 1 ? width / 2 : LEFT + i * (width - LEFT - RIGHT) / (count - 1);
		}

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		Color name = view.getComparisonColor();
		Color ghostColor = new Color(name.getRed(), name.getGreen(), name.getBlue(), GHOST_ALPHA);
		graphics.setColor(ghostColor);
		int y = 0;
		// The last split with a known time. Those that were missed are left out of the line.
		int previous = -1;
		for (int i = 0; i < ghost.size(); i++)
		{
			Integer segment = SplitRows.segment(ghost, i);
			if (segment == null)
			{
				continue;
			}
			int previousY = y;
			y = height(segment, fastest, slowest);
			graphics.setStroke(new BasicStroke(1.5f));
			if (previous >= 0)
			{
				graphics.drawLine(x[previous], previousY, x[i], y);
			}
			previous = i;
			graphics.drawOval(x[i] - 3, y - 3, 6, 6);
		}
		int ghostEnd = y;

		previous = -1;
		for (int i = 0; i < splits.size(); i++)
		{
			Integer segment = SplitRows.segment(splits, i);
			if (segment == null)
			{
				continue;
			}
			Integer other = i < ghost.size() ? SplitRows.segment(ghost, i) : null;
			int previousY = y;
			y = height(segment, fastest, slowest);
			boolean faster = other == null || segment <= other;
			graphics.setColor(faster ? SplitsPainter.AHEAD : SplitsPainter.BEHIND);
			graphics.setStroke(new BasicStroke(2));
			if (previous >= 0)
			{
				graphics.drawLine(x[previous], previousY, x[i], y);
			}
			previous = i;
			graphics.fillOval(x[i] - 3, y - 3, 7, 7);
		}
		if (running)
		{
			// It sinks as time passes, and the split is late once it is below the ghost.
			graphics.setColor(Color.WHITE);
			graphics.fillOval(x[splits.size()] - 3, height(Math.max(live, fastest), fastest, slowest) - 3, 7, 7);
		}
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

		SplitsPainter.drawLeft(graphics, view.getComparisonName(), x[ghost.size() - 1] + 8, ghostEnd + 4, ghostColor);
		for (int i = 0; i < splits.size() && i < ghost.size(); i++)
		{
			// Two dots can touch when the times are close, so the gap is also written.
			Integer segment = SplitRows.segment(splits, i);
			Integer other = SplitRows.segment(ghost, i);
			if (segment == null || other == null)
			{
				continue;
			}
			int gap = segment - other;
			String label = view.getFormat().delta(gap);
			int left = Math.max(2, x[i] - graphics.getFontMetrics().stringWidth(label) / 2);
			int top = height(Math.min(segment, other), fastest, slowest);
			SplitsPainter.drawLeft(graphics, label, left, top - 6, gap <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND);
		}

		String title = "Each split alone";
		SplitsPainter.drawLeft(graphics, title, (width - graphics.getFontMetrics().stringWidth(title)) / 2, 13, Color.WHITE);
		SplitsPainter.drawLeft(graphics, "Faster", 4, 13, SplitsPainter.DIMMED);
		SplitsPainter.drawLeft(graphics, "Slower", 4, HEIGHT - 4, SplitsPainter.DIMMED);
	}

	private static int height(int time, int fastest, int slowest)
	{
		return fastest == slowest ? (TOP + BOTTOM) / 2 : TOP + (time - fastest) * (BOTTOM - TOP) / (slowest - fastest);
	}
}
