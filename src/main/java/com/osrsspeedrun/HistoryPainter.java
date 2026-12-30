package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws how long one step, or the whole run, took in the last runs. Higher is better.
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

	// With more runs than this, only the best and the latest times fit.
	private static final int MAX_LABELS = 5;
	private static final int LABEL_GAP = 4;

	/** How far from the lines a point can still be pointed at. */
	private static final int REACH = 12;
	private static final int BUBBLE_HEIGHT = 17;

	/**
	 * Draws the times of the complete runs, with their average since no other part of the page has it.
	 *
	 * @param hovered the position of the time to show in full, or -1
	 */
	static void paintRuns(Graphics2D graphics, SplitHistory history, TimeFormat format, int width, int hovered)
	{
		paint(graphics, history, "Finish a run to see your times here", format, width, hovered);
		if (history.getTimes().size() > 1)
		{
			SplitsPainter.drawRight(graphics, "Average " + format.ticks(history.getAverage()), width - 10, 21, SplitsPainter.AVERAGE);
		}
	}

	static void paintSplit(Graphics2D graphics, SplitHistory history, TimeFormat format, int width, int hovered)
	{
		paint(graphics, history, "Finish a run to see this split here", format, width, hovered);
	}

	/**
	 * @param y from the top of the graph
	 * @return the position of the time that is pointed at, or -1
	 */
	static int pointAt(SplitHistory history, int x, int y, int width)
	{
		int count = history.getTimes().size();
		if (y < GRAPH_TOP - REACH || y >= HEIGHT || x < 0 || x >= width || count == 0)
		{
			return -1;
		}
		return IntStream.range(0, count).boxed().min(Comparator.comparingInt(i -> Math.abs(pointX(i, count, width) - x))).orElse(-1);
	}

	private static int pointX(int position, int count, int width)
	{
		return count == 1 ? width / 2 : SIDE + position * (width - 2 * SIDE) / (count - 1);
	}

	private static void paint(Graphics2D graphics, SplitHistory history, String empty, TimeFormat format, int width, int hovered)
	{
		List<Integer> times = history.getTimes();
		graphics.setFont(FontManager.getRunescapeSmallFont());
		if (times.isEmpty())
		{
			SplitsPainter.drawLeft(graphics, empty, 10, 21, Stone.DIMMED);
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
			x[i] = pointX(i, times.size(), width);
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
			lines.setColor(history.getOutcome(times.get(i)).getColor());
			lines.fillOval(x[i] - 4, y[i] - 4, 8, 8);
		}
		lines.dispose();

		// The times of long runs only fit next to each other without their tenths, and those of very long ones not even then.
		boolean shortened = !fits(graphics, times.stream().map(format::ticks), width);
		boolean all = x.length <= MAX_LABELS && fits(graphics, times.stream().map(time -> withoutTenths(format.ticks(time))), width);
		for (int i = 0; i < x.length; i++)
		{
			boolean best = times.get(i) == history.getBest();
			if (all || i == x.length - 1 || best && i < x.length - 2)
			{
				String label = all && shortened ? withoutTenths(format.ticks(times.get(i))) : format.ticks(times.get(i));
				int labelWidth = graphics.getFontMetrics().stringWidth(label);
				int left = Math.max(5, Math.min(width - 5 - labelWidth, x[i] - labelWidth / 2));
				SplitsPainter.drawLeft(graphics, label, left, LABELS, history.getOutcome(times.get(i)).getColor());
			}
		}
		if (hovered >= 0 && hovered < x.length)
		{
			paintHovered(graphics, format.ticks(times.get(hovered)), history.getOutcome(times.get(hovered)).getColor(), x[hovered], y[hovered], width);
		}
	}

	/** Makes a point larger, with its time above it. */
	private static void paintHovered(Graphics2D target, String time, Color color, int x, int y, int width)
	{
		Graphics2D graphics = (Graphics2D) target.create();
		int bubbleWidth = graphics.getFontMetrics().stringWidth(time) + 12;
		int left = Math.max(4, Math.min(width - 4 - bubbleWidth, x - bubbleWidth / 2));
		int top = y - 10 - BUBBLE_HEIGHT;
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(Stone.GROOVE);
		graphics.fillOval(x - 7, y - 7, 14, 14);
		graphics.setColor(color);
		graphics.fillOval(x - 5, y - 5, 10, 10);
		graphics.setColor(Stone.GROOVE);
		graphics.fillRoundRect(left, top, bubbleWidth, BUBBLE_HEIGHT, 6, 6);
		graphics.setColor(color);
		graphics.drawRoundRect(left, top, bubbleWidth - 1, BUBBLE_HEIGHT - 1, 6, 6);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		SplitsPainter.drawLeft(graphics, time, left + 6, top + 13, color);
		graphics.dispose();
	}

	private static boolean fits(Graphics2D graphics, Stream<String> labels, int width)
	{
		List<String> list = labels.collect(Collectors.toList());
		int widest = list.stream().mapToInt(label -> graphics.getFontMetrics().stringWidth(label)).max().orElse(0);
		return list.size() < 2 || widest + LABEL_GAP <= (width - 2 * SIDE) / (list.size() - 1);
	}

	private static String withoutTenths(String time)
	{
		int point = time.indexOf('.');
		return point < 0 ? time : time.substring(0, point);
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
