package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws how long one step took in the last runs. As in the other graph, higher is better.
 */
@UtilityClass
class HistoryPainter
{
	static final int HEIGHT = 128;
	static final int HINT_HEIGHT = 21;

	private static final int GRAPH_TOP = 52;
	private static final int GRAPH_BOTTOM = HEIGHT - 12;
	private static final int SIDE = 24;
	private static final Color PERSONAL_BEST_LINE = new Color(255, 210, 63, 150);
	private static final Color AVERAGE_LINE = new Color(156, 201, 255, 130);

	// With more runs than this, only the best and the latest times fit.
	private static final int MAX_LABELS = 6;

	static void paintHint(Graphics2D graphics, int width)
	{
		background(graphics, width, HINT_HEIGHT);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		String hint = "Click a split to see its last runs";
		int x = (width - graphics.getFontMetrics().stringWidth(hint)) / 2;
		SplitsPainter.drawLeft(graphics, hint, x, 15, SplitsPainter.DIMMED);
	}

	static void paint(Graphics2D graphics, Step step, SplitHistory history, SplitsView view, boolean current, int width)
	{
		TimeFormat format = view.getFormat();
		background(graphics, width, HEIGHT);
		List<Integer> times = history.getTimes();

		graphics.setFont(FontManager.getRunescapeFont());
		SplitsPainter.drawLeft(graphics, SplitsPainter.fit(graphics, step.getName(), width - 80), 8, 16, Color.WHITE);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		if (current)
		{
			boolean slow = !times.isEmpty() && view.getTicks() - view.getSplitStart() > history.getAverage();
			SplitsPainter.drawRight(graphics, "Now " + format.elapsedSplit(view), width - 8, 16, slow ? SplitsPainter.BEHIND : SplitsPainter.AHEAD);
		}
		if (times.isEmpty())
		{
			SplitsPainter.drawLeft(graphics, "No finished run yet", 8, 34, SplitsPainter.DIMMED);
			return;
		}
		if (!current)
		{
			String count = times.size() == 1 ? "Last run" : "Last " + times.size() + " runs";
			SplitsPainter.drawRight(graphics, count, width - 8, 16, SplitsPainter.DIMMED);
		}
		SplitsPainter.drawRight(graphics, "Average " + format.ticks(history.getAverage()), width - 8, 30, SplitsPainter.AVERAGE);

		int[] x = new int[times.size()];
		int[] y = new int[times.size()];
		Integer personalBest = history.getPersonalBest();
		int fastest = personalBest == null ? history.getBest() : Math.min(personalBest, history.getBest());
		int slowest = personalBest == null ? history.getWorst() : Math.max(personalBest, history.getWorst());
		if (personalBest != null)
		{
			SplitsPainter.drawLeft(graphics, "PB " + format.ticks(personalBest), 8, 30, SplitsPainter.GOLD);
			paintLine(graphics, height(personalBest, fastest, slowest), PERSONAL_BEST_LINE, width);
		}
		if (times.size() > 1)
		{
			paintLine(graphics, height(history.getAverage(), fastest, slowest), AVERAGE_LINE, width);
		}

		for (int i = 0; i < times.size(); i++)
		{
			x[i] = times.size() == 1 ? width / 2 : SIDE + i * (width - 2 * SIDE) / (times.size() - 1);
			y[i] = height(times.get(i), fastest, slowest);
		}

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setStroke(new BasicStroke(2));
		for (int i = 1; i < x.length; i++)
		{
			graphics.setColor(times.get(i) <= times.get(i - 1) ? SplitsPainter.AHEAD : SplitsPainter.BEHIND);
			graphics.drawLine(x[i - 1], y[i - 1], x[i], y[i]);
		}
		for (int i = 0; i < x.length; i++)
		{
			graphics.setColor(times.get(i) == history.getBest() ? SplitsPainter.GOLD : Color.WHITE);
			graphics.fillOval(x[i] - 3, y[i] - 3, 7, 7);
		}
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

		for (int i = 0; i < x.length; i++)
		{
			boolean best = times.get(i) == history.getBest();
			if (x.length <= MAX_LABELS || best || i == x.length - 1)
			{
				String label = format.ticks(times.get(i));
				int left = x[i] - graphics.getFontMetrics().stringWidth(label) / 2;
				SplitsPainter.drawLeft(graphics, label, left, y[i] - 6, best ? SplitsPainter.GOLD : Color.WHITE);
			}
		}
	}

	private static void paintLine(Graphics2D graphics, int y, Color color, int width)
	{
		graphics.setColor(color);
		graphics.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{4, 4}, 0));
		graphics.drawLine(0, y, width - 1, y);
	}

	private static int height(int time, int fastest, int slowest)
	{
		return fastest == slowest
			? (GRAPH_TOP + GRAPH_BOTTOM) / 2
			: GRAPH_TOP + (time - fastest) * (GRAPH_BOTTOM - GRAPH_TOP) / (slowest - fastest);
	}

	private static void background(Graphics2D graphics, int width, int height)
	{
		graphics.setColor(SplitsPainter.BACKGROUND);
		graphics.fillRect(0, 0, width, height);
		graphics.setStroke(new BasicStroke(1));
		graphics.setColor(SplitsPainter.SEPARATOR);
		graphics.drawLine(0, 0, width - 1, 0);
	}
}
