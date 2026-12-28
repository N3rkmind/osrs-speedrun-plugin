package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

class SplitsOverlay extends Overlay
{
	static final Color AHEAD = new Color(0x3DDC6B);
	static final Color BEHIND = new Color(0xFF5A4F);
	static final Color GOLD = new Color(0xFFD23F);

	private static final Color BACKGROUND = new Color(18, 18, 22, 215);
	private static final Color CURRENT_ROW = new Color(46, 88, 160, 190);
	private static final Color SEPARATOR = new Color(255, 255, 255, 35);
	private static final Color DIMMED = new Color(0xA8A8B0);

	private static final int WIDTH = 214;
	private static final int PADDING = 8;
	private static final int HEADER_HEIGHT = 24;
	private static final int ROW_HEIGHT = 21;
	private static final int FOOTER_HEIGHT = 44;
	private static final int TIME_WIDTH = 54;

	private final SpeedrunPlugin plugin;

	@Inject
	SplitsOverlay(SpeedrunPlugin plugin)
	{
		super(plugin);
		this.plugin = plugin;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!plugin.isOverlayVisible())
		{
			return null;
		}

		int height = HEADER_HEIGHT + plugin.getRows().size() * ROW_HEIGHT + FOOTER_HEIGHT;
		graphics.setColor(BACKGROUND);
		graphics.fillRect(0, 0, WIDTH, height);

		graphics.setFont(FontManager.getRunescapeBoldFont());
		drawCentered(graphics, "Moons of Peril", HEADER_HEIGHT);

		graphics.setFont(FontManager.getRunescapeFont());
		int y = HEADER_HEIGHT;
		for (SplitRow row : plugin.getRows())
		{
			drawRow(graphics, row, y);
			y += ROW_HEIGHT;
		}
		graphics.setColor(SEPARATOR);
		graphics.setStroke(new BasicStroke(1));
		graphics.drawLine(0, y, WIDTH - 1, y);

		graphics.setFont(FontManager.getRunescapeBoldFont().deriveFont(32f));
		String time = TimeFormat.millis(plugin.getElapsedMillis());
		drawRight(graphics, time, WIDTH - PADDING, y + 33, plugin.getTimerColor());

		graphics.setFont(FontManager.getRunescapeSmallFont());
		drawLeft(graphics, "PB", PADDING, y + 19, DIMMED);
		drawLeft(graphics, plugin.getPersonalBestText(), PADDING, y + 33, Color.WHITE);

		return new Dimension(WIDTH, height);
	}

	private static void drawRow(Graphics2D graphics, SplitRow row, int y)
	{
		if (row.isCurrent())
		{
			graphics.setColor(CURRENT_ROW);
			graphics.fillRect(0, y, WIDTH, ROW_HEIGHT);
		}
		graphics.setColor(SEPARATOR);
		graphics.drawLine(0, y, WIDTH - 1, y);

		int baseline = y + 16;
		drawLeft(graphics, row.getName(), PADDING, baseline, Color.WHITE);
		drawRight(graphics, row.getDelta(), WIDTH - PADDING - TIME_WIDTH, baseline, row.getDeltaColor());
		drawRight(graphics, row.getTime(), WIDTH - PADDING, baseline, row.isDone() ? Color.WHITE : DIMMED);
	}

	private static void drawCentered(Graphics2D graphics, String text, int height)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		int x = (WIDTH - metrics.stringWidth(text)) / 2;
		drawLeft(graphics, text, x, (height + metrics.getAscent()) / 2, Color.WHITE);
	}

	private static void drawRight(Graphics2D graphics, String text, int right, int baseline, Color color)
	{
		drawLeft(graphics, text, right - graphics.getFontMetrics().stringWidth(text), baseline, color);
	}

	private static void drawLeft(Graphics2D graphics, String text, int x, int baseline, Color color)
	{
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 1, baseline + 1);
		graphics.setColor(color);
		graphics.drawString(text, x, baseline);
	}
}
