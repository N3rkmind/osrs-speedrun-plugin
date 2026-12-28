package com.osrsspeedrun;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.Function;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws the event messages, which rise towards the timer above them.
 */
@UtilityClass
class EventDropsPainter
{
	static final int HEIGHT = 110;

	private static final int LEFT = 8;

	// The share of its time during which a message fades out.
	private static final float FADE = 0.3f;

	static void paint(Graphics2D graphics, EventDrops drops, Function<GameEvent.Category, Color> colors, int width)
	{
		graphics.setFont(FontManager.getRunescapeBoldFont());
		drops.forEachVisible(System.nanoTime(), (event, progress) ->
			draw(graphics, event.getText(), colors.apply(event.getCategory()), progress, width));
	}

	private static void draw(Graphics2D graphics, String text, Color color, float progress, int width)
	{
		String shown = SplitsPainter.fit(graphics, text, width - LEFT);
		int alpha = Math.round(255 * Math.min(1, (1 - progress) / FADE));
		int top = graphics.getFontMetrics().getAscent();
		int y = HEIGHT - Math.round((HEIGHT - top) * progress);

		graphics.setColor(new Color(0, 0, 0, alpha));
		graphics.drawString(shown, LEFT + 1, y + 1);
		graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
		graphics.drawString(shown, LEFT, y);
	}
}
