package com.osrsspeedrun;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import java.util.stream.IntStream;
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

	private static final int PADDING = 10;
	private static final int BAR_TOP = 98;
	private static final int BAR_HEIGHT = 12;
	private static final Color BAR_LIGHT = new Color(0xFFB84D);
	private static final Color BAR_DARK = new Color(0xC96F0C);
	private static final Color BEHIND = new Color(0xFF7A69);

	/** Eclipse, Blue, Blood and the chest. Other speedruns use them in turn. */
	private static final Color[] ACCENTS = {new Color(0xE8A33D), new Color(0x6FA8DC), new Color(0xD9483C), new Color(0xE9C46A)};

	static Color getAccent(Route route, Step step)
	{
		return ACCENTS[Math.max(0, route.getSteps().indexOf(step)) % ACCENTS.length];
	}

	static void paintChip(Graphics g, SplitsView view, SplitRow row, Color accent, boolean selected, int width, int height)
	{
		Graphics2D graphics = (Graphics2D) g;
		Stone.paintCard(graphics, 0, 0, width, height);
		if (row.isCurrent())
		{
			graphics.setColor(Stone.CURRENT);
			graphics.fillRect(2, 2, width - 4, height - 4);
		}
		graphics.setColor(accent);
		graphics.fillRect(2, 2, width - 4, 2);
		if (selected)
		{
			graphics.setColor(Stone.ORANGE);
			graphics.drawRect(0, 0, width - 1, height - 1);
			graphics.drawRect(1, 1, width - 3, height - 3);
		}

		graphics.setFont(FontManager.getRunescapeSmallFont());
		drawCentered(graphics, SplitsPainter.fit(graphics, getShortName(row.getStep()), width - 6), 19, width, Color.WHITE);

		Integer best = SplitHistory.timeOf(row.getStep(), view.getPersonalBestSplits());
		Integer time = SplitHistory.timeOf(row.getStep(), view.getSplits());
		if (row.isCurrent())
		{
			drawCentered(graphics, "now", 35, width, Stone.YELLOW);
		}
		else if (time != null && best != null)
		{
			drawCentered(graphics, view.getFormat().delta(time - best), 35, width, time <= best ? SplitsPainter.AHEAD : BEHIND);
		}
		else
		{
			Integer known = time == null && !row.isDone() ? best : time;
			drawCentered(graphics, known == null ? "-" : view.getFormat().ticks(known), 35, width, Stone.DIMMED);
		}
		graphics.dispose();
	}

	private static String getShortName(Step step)
	{
		return step.getName().replaceFirst("^(\\w+) Moon$", "$1").replaceFirst("^Lunar Chest$", "Chest");
	}

	static void paintHero(Graphics2D graphics, SplitsView view, SplitRow row, SplitHistory history, int width)
	{
		Stone.paintHero(graphics, 0, 0, width, HERO_HEIGHT);
		List<SplitRow> rows = view.getRows();
		graphics.setFont(FontManager.getRunescapeSmallFont());
		String position = rows.indexOf(row) + 1 + " of " + rows.size();
		int positionWidth = graphics.getFontMetrics().stringWidth(position);
		SplitsPainter.drawRight(graphics, position, width - PADDING, 21, Stone.DIMMED);
		graphics.setFont(FontManager.getRunescapeBoldFont());
		SplitsPainter.drawLeft(graphics, SplitsPainter.fit(graphics, row.getStep().getName(), width - 3 * PADDING - positionWidth), PADDING, 21, Color.WHITE);

		TimeFormat format = view.getFormat();
		Integer best = history.getPersonalBest();
		Integer done = SplitHistory.timeOf(row.getStep(), view.getSplits());
		Integer time = row.isCurrent() ? Integer.valueOf(view.getTicks() - view.getSplitStart()) : done;
		String large = row.isCurrent() ? format.elapsedSplit(view) : time != null ? format.ticks(time) : best != null ? format.ticks(best) : "-";
		graphics.setFont(FontManager.getRunescapeBoldFont().deriveFont(48f));
		drawLarge(graphics, large, 68, width, time == null ? SplitsPainter.GOLD : Stone.YELLOW);

		graphics.setFont(FontManager.getRunescapeFont());
		Color color = time == null || best == null || row.isCurrent() && time <= best ? Color.WHITE : time <= best ? SplitsPainter.AHEAD : BEHIND;
		drawCentered(graphics, describe(format, time, best, row.isCurrent()), 87, width, color);

		paintBar(graphics, time, best, history, width);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		SplitsPainter.drawLeft(graphics, "PB " + (best == null ? "-" : format.ticks(best)), PADDING, 128, SplitsPainter.GOLD);
		String average = history.getTimes().isEmpty() ? "-" : format.ticks(history.getAverage());
		SplitsPainter.drawRight(graphics, "Average " + average, width - PADDING, 128, SplitsPainter.AVERAGE);
	}

	/**
	 * Says how this split compares with the personal best.
	 *
	 * @param time how long the split took, or takes so far, or null if it was not reached
	 */
	static String describe(TimeFormat format, @Nullable Integer time, @Nullable Integer best, boolean current)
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
			return time <= best ? format.ticks(best - time) + " left to match PB" : format.delta(time - best) + " over your PB";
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
		int longest = IntStream.of(time == null ? 0 : time, best == null ? 0 : best, average == null ? 0 : average).max().orElse(0);
		if (longest == 0)
		{
			return;
		}
		// Some room after the last mark, so that it does not look like the end.
		double scale = (barWidth - 2) / (longest * 1.12);
		if (time != null)
		{
			graphics.setPaint(new GradientPaint(0, BAR_TOP, BAR_LIGHT, 0, BAR_TOP + BAR_HEIGHT, BAR_DARK));
			graphics.fillRect(left + 1, BAR_TOP + 1, (int) (time * scale), BAR_HEIGHT - 2);
		}
		if (average != null)
		{
			graphics.setColor(SplitsPainter.AVERAGE);
			graphics.fillRect(left + (int) (average * scale), BAR_TOP - 2, 3, BAR_HEIGHT + 4);
		}
		if (best != null)
		{
			graphics.setColor(SplitsPainter.GOLD);
			graphics.fillRect(left + (int) (best * scale), BAR_TOP - 2, 3, BAR_HEIGHT + 4);
		}
	}

	static void paintTotal(Graphics2D graphics, SplitsView view, int width)
	{
		Stone.paintCard(graphics, 0, 0, width, TOTAL_HEIGHT);
		TimeFormat format = view.getFormat();
		graphics.setFont(FontManager.getRunescapeBoldFont());
		String total = format.elapsed(view);
		int totalWidth = graphics.getFontMetrics().stringWidth(total);
		SplitsPainter.drawRight(graphics, total, width - PADDING, 20, Color.WHITE);
		graphics.setFont(FontManager.getRunescapeFont());
		SplitsPainter.drawLeft(graphics, "Total", PADDING, 20, Color.WHITE);
		if (view.getPhase() != Run.Phase.WAITING && view.getGraph().isAvailable())
		{
			int delta = view.getGraph().getLatestDelta();
			SplitsPainter.drawRight(graphics, format.delta(delta), width - PADDING - totalWidth - 8, 20, delta <= 0 ? SplitsPainter.AHEAD : BEHIND);
		}
		drawTime(graphics, "Best possible", view.getBestPossibleTime(), format, 38, width);
		drawTime(graphics, "Sum of best", view.getSumOfBest(), format, 55, width);
	}

	private static void drawTime(Graphics2D graphics, String name, @Nullable Integer ticks, TimeFormat format, int baseline, int width)
	{
		SplitsPainter.drawLeft(graphics, name, PADDING, baseline, Stone.DIMMED);
		SplitsPainter.drawRight(graphics, ticks == null ? "-" : format.ticks(ticks), width - PADDING, baseline, Stone.DIMMED);
	}

	private static void drawLarge(Graphics2D graphics, String text, int baseline, int width, Color color)
	{
		int left = (width - graphics.getFontMetrics().stringWidth(text)) / 2;
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, left + 3, baseline + 3);
		graphics.setColor(color);
		graphics.drawString(text, left, baseline);
	}

	private static void drawCentered(Graphics2D graphics, String text, int baseline, int width, Color color)
	{
		SplitsPainter.drawLeft(graphics, text, (width - graphics.getFontMetrics().stringWidth(text)) / 2, baseline, color);
	}
}
