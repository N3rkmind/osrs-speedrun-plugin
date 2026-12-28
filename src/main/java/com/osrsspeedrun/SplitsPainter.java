package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws the timer and its splits, for both the overlay and the side panel.
 */
@UtilityClass
class SplitsPainter
{
	static final Color AHEAD = new Color(0x3DDC6B);
	static final Color BEHIND = new Color(0xFF5A4F);
	static final Color GOLD = new Color(0xFFD23F);

	static final Color BACKGROUND = new Color(18, 18, 22, 215);
	private static final Color CURRENT_ROW = new Color(46, 88, 160, 190);
	static final Color SEPARATOR = new Color(255, 255, 255, 35);
	static final Color DIMMED = new Color(0xA8A8B0);

	private static final int PADDING = 8;
	private static final int HEADER_HEIGHT = 24;
	private static final int ROW_HEIGHT = 21;
	private static final int FOOTER_HEIGHT = 44;
	private static final int TIME_WIDTH = 54;
	static final int DETAILS_HEIGHT = 2 * ROW_HEIGHT;

	static int height(SplitsView view)
	{
		return HEADER_HEIGHT + view.getRows().size() * ROW_HEIGHT + FOOTER_HEIGHT;
	}

	/**
	 * @return the step whose row is at this height, or null
	 */
	@Nullable
	static Step stepAt(SplitsView view, int y)
	{
		int row = Math.floorDiv(y - HEADER_HEIGHT, ROW_HEIGHT);
		return row >= 0 && row < view.getRows().size() ? view.getRows().get(row).getStep() : null;
	}

	static void paint(Graphics2D graphics, SplitsView view, int width)
	{
		graphics.setColor(BACKGROUND);
		graphics.fillRect(0, 0, width, height(view));

		graphics.setFont(FontManager.getRunescapeBoldFont());
		drawCentered(graphics, fit(graphics, view.getRoute().getName(), width - 2 * PADDING), width, HEADER_HEIGHT);

		graphics.setFont(FontManager.getRunescapeFont());
		int y = HEADER_HEIGHT;
		for (SplitRow row : view.getRows())
		{
			drawRow(graphics, row, y, width);
			y += ROW_HEIGHT;
		}
		graphics.setColor(SEPARATOR);
		graphics.setStroke(new BasicStroke(1));
		graphics.drawLine(0, y, width - 1, y);

		graphics.setFont(FontManager.getRunescapeBoldFont().deriveFont(32f));
		String time = view.getFormat().elapsed(view);
		drawRight(graphics, time, width - PADDING, y + 33, view.getTimerColor());

		graphics.setFont(FontManager.getRunescapeSmallFont());
		drawLeft(graphics, "PB", PADDING, y + 19, DIMMED);
		drawLeft(graphics, view.getPersonalBest(), PADDING, y + 33, Color.WHITE);
	}

	/**
	 * Draws the lines shown only in the side panel.
	 */
	static void paintDetails(Graphics2D graphics, SplitsView view, int width)
	{
		graphics.setColor(BACKGROUND);
		graphics.fillRect(0, 0, width, DETAILS_HEIGHT);
		graphics.setFont(FontManager.getRunescapeFont());

		Integer previous = view.getPreviousSegment();
		drawDetail(graphics, "Previous segment", previous == null ? "-" : view.getFormat().delta(previous),
			previous == null ? DIMMED : previous <= 0 ? AHEAD : BEHIND, 0, width);

		Integer best = view.getBestPossibleTime();
		drawDetail(graphics, "Best possible time", best == null ? "-" : view.getFormat().ticks(best),
			best == null ? DIMMED : Color.WHITE, ROW_HEIGHT, width);
	}

	private static void drawDetail(Graphics2D graphics, String name, String value, Color color, int y, int width)
	{
		graphics.setColor(SEPARATOR);
		graphics.drawLine(0, y, width - 1, y);
		drawLeft(graphics, name, PADDING, y + 16, DIMMED);
		drawRight(graphics, value, width - PADDING, y + 16, color);
	}

	private static void drawRow(Graphics2D graphics, SplitRow row, int y, int width)
	{
		if (row.isCurrent())
		{
			graphics.setColor(CURRENT_ROW);
			graphics.fillRect(0, y, width, ROW_HEIGHT);
		}
		graphics.setColor(SEPARATOR);
		graphics.drawLine(0, y, width - 1, y);

		int baseline = y + 16;
		int nameWidth = width - 3 * PADDING - TIME_WIDTH - graphics.getFontMetrics().stringWidth(row.getDelta());
		drawLeft(graphics, fit(graphics, row.getStep().getName(), nameWidth), PADDING, baseline, Color.WHITE);
		drawRight(graphics, row.getDelta(), width - PADDING - TIME_WIDTH, baseline, row.getDeltaColor());
		drawRight(graphics, row.getTime(), width - PADDING, baseline, row.isDone() ? Color.WHITE : DIMMED);
	}

	/**
	 * Shortens a text that is too wide.
	 */
	static String fit(Graphics2D graphics, String text, int width)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		if (metrics.stringWidth(text) <= width)
		{
			return text;
		}
		int length = text.length();
		while (length > 0 && metrics.stringWidth(text.substring(0, length) + "...") > width)
		{
			length--;
		}
		return text.substring(0, length).trim() + "...";
	}

	static void drawCentered(Graphics2D graphics, String text, int width, int height)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		int x = (width - metrics.stringWidth(text)) / 2;
		drawLeft(graphics, text, x, (height + metrics.getAscent()) / 2, Color.WHITE);
	}

	static void drawRight(Graphics2D graphics, String text, int right, int baseline, Color color)
	{
		drawLeft(graphics, text, right - graphics.getFontMetrics().stringWidth(text), baseline, color);
	}

	static void drawLeft(Graphics2D graphics, String text, int x, int baseline, Color color)
	{
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 1, baseline + 1);
		graphics.setColor(color);
		graphics.drawString(text, x, baseline);
	}
}
