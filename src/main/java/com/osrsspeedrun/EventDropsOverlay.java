package com.osrsspeedrun;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

class EventDropsOverlay extends Overlay
{
	private static final Dimension SIZE = new Dimension(300, 130);
	private static final Color TEXT = new Color(0xFFD23F);

	// The share of its time during which a message fades out.
	private static final float FADE = 0.3f;

	private final EventDrops drops;

	@Inject
	EventDropsOverlay(SpeedrunPlugin plugin)
	{
		super(plugin);
		this.drops = plugin.getEventDrops();
		setPosition(OverlayPosition.TOP_CENTER);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (drops.isEmpty())
		{
			return null;
		}

		graphics.setFont(FontManager.getRunescapeBoldFont());
		drops.forEachVisible(System.nanoTime(), (text, progress) -> draw(graphics, text, progress));
		return SIZE;
	}

	private static void draw(Graphics2D graphics, String text, float progress)
	{
		int alpha = Math.round(255 * Math.min(1, (1 - progress) / FADE));
		int x = (SIZE.width - graphics.getFontMetrics().stringWidth(text)) / 2;
		int top = graphics.getFontMetrics().getAscent();
		int y = SIZE.height - Math.round((SIZE.height - top) * progress);

		graphics.setColor(new Color(0, 0, 0, alpha));
		graphics.drawString(text, x + 1, y + 1);
		graphics.setColor(new Color(TEXT.getRed(), TEXT.getGreen(), TEXT.getBlue(), alpha));
		graphics.drawString(text, x, y);
	}
}
