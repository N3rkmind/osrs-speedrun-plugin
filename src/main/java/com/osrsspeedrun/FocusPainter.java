package com.osrsspeedrun;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.List;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws the parts of the timer page. Each split is compared with the same split of the personal best, on its own.
 */
@UtilityClass
class FocusPainter
{
	static final int HERO_HEIGHT = 138;
	static final int TOTAL_HEIGHT = 66;

	private static final int ROW_HEIGHT = 23;
	private static final int LIST_BORDER = 2;
	private static final int PADDING = 10;
	private static final int BAR_TOP = 98;
	private static final int BAR_HEIGHT = 12;
	private static final Color BAR_LIGHT = new Color(0xFFB84D);
	private static final Color BAR_DARK = new Color(0xC96F0C);
	private static final Color BEHIND = new Color(0xFF7A69);

	/** Eclipse, Blue, Blood and the chest. Other speedruns use them in turn. */
	private static final Color[] ACCENTS = {new Color(0xE8A33D), new Color(0x6FA8DC), new Color(0xD9483C), new Color(0xE9C46A)};

	/** All splits of a group have its color. */
	private static Color getAccent(SplitsView view, PanelLine line)
	{
		int position = line.getGroup() == null ? view.getRoute().getSteps().indexOf(line.getRow().getStep()) : view.getGroups().indexOf(line.getGroup());
		return ACCENTS[Math.max(0, position) % ACCENTS.length];
	}

	/**
	 * Draws the splits as a list, one on each line: its name, how it compares with the personal best, and how long it took.
	 * A split that was not reached shows the time to beat.
	 */
	static void paintList(Graphics2D graphics, SplitsView view, List<PanelLine> lines, @Nullable PanelLine selected, int width)
	{
		Stone.paintCard(graphics, 0, 0, width, listHeight(lines.size()));
		graphics.setFont(FontManager.getRunescapeFont());
		int timeWidth = lines.stream().mapToInt(line -> SplitsPainter.timeWidth(graphics, getTime(view, line))).max().orElse(0);
		for (int i = 0; i < lines.size(); i++)
		{
			paintRow(graphics, view, lines.get(i), LIST_BORDER + i * ROW_HEIGHT, i > 0, lines.get(i).isSame(selected), timeWidth, width);
		}
	}

	static int listHeight(int rows)
	{
		return rows * ROW_HEIGHT + 2 * LIST_BORDER;
	}

	/**
	 * Finds which line of the list is at this height, or -1 if none is.
	 */
	static int rowAt(int y, int rows)
	{
		int index = Math.floorDiv(y - LIST_BORDER, ROW_HEIGHT);
		return index < rows ? Math.max(-1, index) : -1;
	}

	private static void paintRow(Graphics2D graphics, SplitsView view, PanelLine line, int y, boolean separated, boolean selected, int timeWidth, int width)
	{
		int inner = width - 2 * LIST_BORDER;
		if (line.isCurrent())
		{
			graphics.setColor(Stone.CURRENT);
			graphics.fillRect(LIST_BORDER, y, inner, ROW_HEIGHT);
		}
		if (separated)
		{
			graphics.setColor(SplitsPainter.SEPARATOR);
			graphics.drawLine(LIST_BORDER, y, LIST_BORDER + inner - 1, y);
		}
		graphics.setColor(getAccent(view, line));
		graphics.fillRect(LIST_BORDER, y + 1, 3, ROW_HEIGHT - 1);
		if (selected)
		{
			graphics.setColor(Stone.ORANGE);
			graphics.drawRect(0, y - 1, width - 1, ROW_HEIGHT + 1);
			graphics.drawRect(1, y, width - 3, ROW_HEIGHT - 1);
		}

		int baseline = y + 17;
		int right = width - PADDING;
		Integer time = line.timeOf(view.getSplits());
		Color color = line.isCurrent() ? Stone.YELLOW : time != null ? Color.WHITE : Stone.DIMMED;
		SplitsPainter.drawTimeRight(graphics, getTime(view, line), right, baseline, color);
		right -= timeWidth + 8;

		Integer difference = line.compare(view.getSplits(), view.getPersonalBestSplits());
		if (difference != null)
		{
			String delta = view.getFormat().delta(difference);
			SplitsPainter.drawTimeRight(graphics, delta, right, baseline, difference <= 0 ? SplitsPainter.AHEAD : BEHIND);
			right -= SplitsPainter.timeWidth(graphics, delta) + 8;
		}
		int left = PADDING;
		if (line.isGroup())
		{
			paintArrow(graphics, left, y + ROW_HEIGHT / 2, line.isOpen());
			left += 11;
		}
		else if (line.getGroup() != null && !line.getGroup().isSingle())
		{
			left += 11;
		}
		String name = line.getName();
		if (graphics.getFontMetrics().stringWidth(name) > right - left)
		{
			graphics.setFont(FontManager.getRunescapeSmallFont());
		}
		SplitsPainter.drawLeft(graphics, SplitsPainter.fit(graphics, name, right - left), left, baseline, Color.WHITE);
		graphics.setFont(FontManager.getRunescapeFont());
	}

	/** Points down if the splits of the group are listed under it. */
	private static void paintArrow(Graphics2D graphics, int x, int middle, boolean open)
	{
		graphics.setColor(Stone.ORANGE);
		if (open)
		{
			graphics.fillPolygon(new int[]{x, x + 8, x + 4}, new int[]{middle - 2, middle - 2, middle + 3}, 3);
		}
		else
		{
			graphics.fillPolygon(new int[]{x + 1, x + 6, x + 1}, new int[]{middle - 4, middle, middle + 4}, 3);
		}
	}

	/**
	 * How long this took on its own, or takes so far. Before it is reached, how long it took in the personal best.
	 */
	private static String getTime(SplitsView view, PanelLine line)
	{
		if (line.isCurrent())
		{
			return view.getFormat().elapsedSince(view, line.getStart(view));
		}
		boolean done = line.isGroup() ? line.getGroup().isDone() : line.getRow().isDone();
		Integer time = line.timeOf(done ? view.getSplits() : view.getPersonalBestSplits());
		return time == null ? "-" : view.getFormat().ticks(time);
	}

	private static String getPosition(SplitsView view, PanelLine line)
	{
		return line.isGroup() ? line.getGroup().getCount() + " of " + line.getGroup().getSize()
			: view.getRows().indexOf(line.getRow()) + 1 + " of " + view.getRows().size();
	}

	static void paintHero(Graphics2D graphics, SplitsView view, PanelLine line, SplitHistory history, int width)
	{
		Stone.paintHero(graphics, 0, 0, width, HERO_HEIGHT);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		String position = getPosition(view, line);
		int positionWidth = graphics.getFontMetrics().stringWidth(position);
		SplitsPainter.drawRight(graphics, position, width - PADDING, 21, Stone.DIMMED);
		graphics.setFont(FontManager.getRunescapeBoldFont());
		SplitsPainter.drawLeft(graphics, SplitsPainter.fit(graphics, line.getName(), width - 3 * PADDING - positionWidth), PADDING, 21, Color.WHITE);

		TimeFormat format = view.getFormat();
		boolean current = line.isCurrent();
		Integer best = history.getPersonalBest();
		Integer done = line.timeOf(view.getSplits());
		Integer time = current ? Integer.valueOf(view.getTicks() - line.getStart(view)) : done;
		String large = current ? format.elapsedSince(view, line.getStart(view)) : time != null ? format.ticks(time) : best != null ? format.ticks(best) : "-";
		graphics.setFont(FontManager.getRunescapeBoldFont().deriveFont(48f));
		drawLarge(graphics, large, 68, width, time == null ? SplitsPainter.GOLD : Stone.YELLOW);

		graphics.setFont(FontManager.getRunescapeFont());
		Integer average = history.getTimes().isEmpty() ? null : Integer.valueOf(history.getAverage());
		Color color = time == null || best == null || current && time <= best ? Color.WHITE : time <= best ? SplitsPainter.AHEAD
			: current && average != null && time <= average ? SplitsPainter.AVERAGE : BEHIND;
		drawCentered(graphics, describe(format, time, best, average, current), 87, width, color);

		paintBar(graphics, time, best, history, width);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		SplitsPainter.drawLeft(graphics, "PB " + (best == null ? "-" : format.ticks(best)), PADDING, 128, SplitsPainter.GOLD);
		SplitsPainter.drawRight(graphics, "Average " + (average == null ? "-" : format.ticks(average)), width - PADDING, 128, SplitsPainter.AVERAGE);
	}

	/**
	 * Says how this split compares with the personal best, or with the average once only that can still be matched.
	 *
	 * @param time how long the split took, or takes so far, or null if it was not reached
	 */
	static String describe(TimeFormat format, @Nullable Integer time, @Nullable Integer best, @Nullable Integer average, boolean current)
	{
		if (best == null)
		{
			return "No personal best yet";
		}
		if (time == null)
		{
			return "Time to beat";
		}
		if (current)
		{
			if (time <= best)
			{
				return format.ticks(best - time) + " left to match PB";
			}
			return average != null && time <= average ? format.ticks(average - time) + " to match average" : format.delta(time - best) + " over your PB";
		}
		return format.delta(time - best) + " vs PB";
	}

	private static void paintBar(Graphics2D graphics, @Nullable Integer time, @Nullable Integer best, SplitHistory history, int width)
	{
		int left = PADDING;
		int barWidth = width - 2 * PADDING;
		graphics.setColor(Color.BLACK);
		graphics.drawRect(left, BAR_TOP, barWidth - 1, BAR_HEIGHT - 1);
		graphics.setColor(Stone.GROOVE);
		graphics.fillRect(left + 1, BAR_TOP + 1, barWidth - 2, BAR_HEIGHT - 2);

		Integer average = history.getTimes().isEmpty() ? null : Integer.valueOf(history.getAverage());
		// The bar ends with the slower of the two, usually the average, and stays full after it.
		int longest = Math.max(best == null ? 0 : best, average == null ? 0 : average);
		if (longest == 0)
		{
			return;
		}
		double scale = (barWidth - 2) / (double) longest;
		if (time != null)
		{
			graphics.setPaint(new GradientPaint(0, BAR_TOP, BAR_LIGHT, 0, BAR_TOP + BAR_HEIGHT, BAR_DARK));
			graphics.fillRect(left + 1, BAR_TOP + 1, (int) (Math.min(time, longest) * scale), BAR_HEIGHT - 2);
		}
		if (average != null)
		{
			graphics.setColor(SplitsPainter.AVERAGE);
			graphics.fillRect(left + Math.min((int) (average * scale), barWidth - 3), BAR_TOP - 2, 3, BAR_HEIGHT + 4);
		}
		if (best != null)
		{
			graphics.setColor(SplitsPainter.GOLD);
			graphics.fillRect(left + Math.min((int) (best * scale), barWidth - 3), BAR_TOP - 2, 3, BAR_HEIGHT + 4);
		}
	}

	static void paintTotal(Graphics2D graphics, SplitsView view, int width)
	{
		TimeFormat format = view.getFormat();
		graphics.setFont(FontManager.getRunescapeBoldFont());
		boolean waiting = view.getPhase() == Run.Phase.WAITING;
		String total = waiting ? view.getPersonalBest() : format.elapsed(view);
		int totalWidth = SplitsPainter.timeWidth(graphics, total);
		Color color = waiting ? SplitsPainter.GOLD : view.getPhase() == Run.Phase.FINISHED ? view.getTimerColor() : Color.WHITE;
		SplitsPainter.drawTimeRight(graphics, total, width - PADDING, 20, color);
		graphics.setFont(FontManager.getRunescapeFont());
		SplitsPainter.drawLeft(graphics, waiting ? "Personal best" : "Total", PADDING, 20, Color.WHITE);
		if (!waiting && view.getGraph().isAvailable())
		{
			int delta = view.getGraph().getLatestDelta();
			SplitsPainter.drawTimeRight(graphics, format.delta(delta), width - PADDING - totalWidth - 8, 20, delta <= 0 ? SplitsPainter.AHEAD : BEHIND);
		}
		drawTime(graphics, "Best possible", view.getBestPossibleTime(), format, 38, width);
		drawTime(graphics, "Sum of best", view.getSumOfBest(), format, 55, width);
	}

	private static void drawTime(Graphics2D graphics, String name, @Nullable Integer ticks, TimeFormat format, int baseline, int width)
	{
		SplitsPainter.drawLeft(graphics, name, PADDING, baseline, Stone.DIMMED);
		SplitsPainter.drawTimeRight(graphics, ticks == null ? "-" : format.ticks(ticks), width - PADDING, baseline, Stone.DIMMED);
	}

	private static void drawLarge(Graphics2D graphics, String text, int baseline, int width, Color color)
	{
		int left = (width - SplitsPainter.timeWidth(graphics, text)) / 2;
		SplitsPainter.drawTime(graphics, text, left + 3, baseline + 3, Color.BLACK);
		SplitsPainter.drawTime(graphics, text, left, baseline, color);
	}

	private static void drawCentered(Graphics2D graphics, String text, int baseline, int width, Color color)
	{
		SplitsPainter.drawTimeLeft(graphics, text, (width - SplitsPainter.timeWidth(graphics, text)) / 2, baseline, color);
	}
}
