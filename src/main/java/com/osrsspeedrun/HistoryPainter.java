package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws how long one step took in the last runs. Higher is better.
 */
@UtilityClass
class HistoryPainter
{
	static final int HEIGHT = 116;

	private static final int GRAPH_TOP = 34;
	private static final int GRAPH_BOTTOM = 80;
	private static final int LABELS = 104;
	private static final int SIDE = 26;
	private static final Color PERSONAL_BEST_LINE = new Color(255, 210, 63, 170);
	private static final Color AVERAGE_LINE = new Color(156, 201, 255, 130);
	private static final Color AREA = new Color(255, 152, 31, 110);
	private static final Color POINT = new Color(0xF5E6C8);

	// With more runs than this, only the best and the latest times fit.
	private static final int MAX_LABELS = 5;

	static void paint(Graphics2D graphics, SplitHistory history, TimeFormat format, int width)
	{
		Stone.paintCard(graphics, 0, 0, width, HEIGHT);
		List<Integer> times = history.getTimes();
		graphics.setFont(FontManager.getRunescapeSmallFont());
		if (times.isEmpty())
		{
			SplitsPainter.drawLeft(graphics, "Finish a run to see this split here", 10, 21, Stone.DIMMED);
			return;
		}
		SplitsPainter.drawLeft(graphics, times.size() == 1 ? "Last run" : "Last " + times.size() + " runs", 10, 21, Color.WHITE);

		Integer personalBest = history.getPersonalBest();
		int fastest = personalBest == null ? history.getBest() : Math.min(personalBest, history.getBest());
		int slowest = personalBest == null ? history.getWorst() : Math.max(personalBest, history.getWorst());
		int[] x = new int[times.size()];
		int[] y = new int[times.size()];
		for (int i = 0; i < times.size(); i++)
		{
			x[i] = times.size() == 1 ? width / 2 : SIDE + i * (width - 2 * SIDE) / (times.size() - 1);
			y[i] = height(times.get(i), fastest, slowest);
		}

		Graphics2D lines = (Graphics2D) graphics.create();
		lines.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		paintArea(lines, x, y);
		if (times.size() > 1)
		{
			paintLine(lines, height(history.getAverage(), fastest, slowest), AVERAGE_LINE, width);
		}
		if (personalBest != null)
		{
			paintLine(lines, height(personalBest, fastest, slowest), PERSONAL_BEST_LINE, width);
		}
		lines.setStroke(new BasicStroke(2));
		lines.setColor(Stone.ORANGE);
		lines.drawPolyline(x, y, x.length);
		for (int i = 0; i < x.length; i++)
		{
			lines.setColor(times.get(i) == history.getBest() ? SplitsPainter.GOLD : POINT);
			lines.fillOval(x[i] - 4, y[i] - 4, 8, 8);
		}
		lines.dispose();

		for (int i = 0; i < x.length; i++)
		{
			boolean best = times.get(i) == history.getBest();
			if (x.length <= MAX_LABELS || i == x.length - 1 || best && i < x.length - 2)
			{
				String label = format.ticks(times.get(i));
				int labelWidth = graphics.getFontMetrics().stringWidth(label);
				int left = Math.max(5, Math.min(width - 5 - labelWidth, x[i] - labelWidth / 2));
				SplitsPainter.drawLeft(graphics, label, left, LABELS, best ? SplitsPainter.GOLD : Stone.DIMMED);
			}
		}
	}

	private static void paintArea(Graphics2D graphics, int[] x, int[] y)
	{
		Polygon area = new Polygon(x, y, x.length);
		area.addPoint(x[x.length - 1], GRAPH_BOTTOM + 8);
		area.addPoint(x[0], GRAPH_BOTTOM + 8);
		graphics.setPaint(new GradientPaint(0, GRAPH_TOP, AREA, 0, GRAPH_BOTTOM + 8, new Color(255, 152, 31, 0)));
		graphics.fill(area);
	}

	private static void paintLine(Graphics2D graphics, int y, Color color, int width)
	{
		graphics.setColor(color);
		graphics.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{4, 4}, 0));
		graphics.drawLine(8, y, width - 9, y);
	}

	private static int height(int time, int fastest, int slowest)
	{
		return fastest == slowest
			? (GRAPH_TOP + GRAPH_BOTTOM) / 2
			: GRAPH_TOP + (time - fastest) * (GRAPH_BOTTOM - GRAPH_TOP) / (slowest - fastest);
	}
}
