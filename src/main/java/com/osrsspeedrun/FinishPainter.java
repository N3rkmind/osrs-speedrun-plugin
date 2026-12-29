package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.Random;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws the end of a run around the timer: a sweep of light for any run, with gold and confetti for a personal best.
 */
@UtilityClass
class FinishPainter
{
	static final int BANNER_HEIGHT = 46;
	static final int COUNTDOWN_HEIGHT = 5;

	private static final Color FINISH = new Color(0x7FD4FF);
	private static final Color[] CONFETTI = {SplitsPainter.GOLD, SplitsPainter.AHEAD, FINISH, new Color(0xE29BFF), new Color(0xFF9F45)};

	private static final int SWEEP_MILLIS = 900;
	private static final int SWEEP_WIDTH = 70;
	private static final int POP_MILLIS = 350;
	private static final int FINISH_GLOW_MILLIS = 2500;
	private static final int BEST_GLOW_MILLIS = 8000;
	private static final int PULSE_MILLIS = 1200;
	private static final int CONFETTI_MILLIS = 4000;
	private static final int CONFETTI_COUNT = 80;
	private static final float GRAVITY = 160;

	/**
	 * Draws the banner, which stays as long as the timer does.
	 */
	static void paintBanner(Graphics2D graphics, Finish finish, int y, int width, boolean animated)
	{
		Color color = getColor(finish);
		graphics.setColor(SplitsPainter.BACKGROUND);
		graphics.fillRect(0, y, width, BANNER_HEIGHT);
		graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 45));
		graphics.fillRect(0, y, width, BANNER_HEIGHT);

		// The title starts large and settles to its size.
		float pop = animated ? Math.max(0, 1 - finish.getAgeMillis() / (float) POP_MILLIS) : 0;
		Font font = FontManager.getRunescapeBoldFont();
		graphics.setFont(font.deriveFont(font.getSize2D() * (1 + pop)));
		drawCentered(graphics, !finish.isCounted() ? "Not counted" : finish.isPersonalBest() ? "NEW PERSONAL BEST!" : "Run complete", y + 20, width, color);
		graphics.setFont(FontManager.getRunescapeFont());
		drawCentered(graphics, SplitsPainter.fit(graphics, finish.getDetail(), width - 8), y + 38, width, Color.WHITE);
	}

	private static Color getColor(Finish finish)
	{
		return !finish.isCounted() ? SplitsPainter.BEHIND : finish.isPersonalBest() ? SplitsPainter.GOLD : FINISH;
	}

	/**
	 * Draws the bar that empties until the result disappears.
	 *
	 * @param left the part of the time that is left, from 1 to 0
	 */
	static void paintCountdown(Graphics2D graphics, Finish finish, float left, int y, int width)
	{
		graphics.setColor(SplitsPainter.BACKGROUND);
		graphics.fillRect(0, y, width, COUNTDOWN_HEIGHT);
		graphics.setColor(getColor(finish));
		graphics.fillRect(0, y + 1, Math.round(width * Math.max(0, left)), COUNTDOWN_HEIGHT - 1);
	}

	/**
	 * Draws the moving part over the timer and its banner.
	 */
	static void paintEffects(Graphics2D graphics, Finish finish, int width, int height)
	{
		long age = finish.getAgeMillis();
		Color color = finish.isPersonalBest() ? SplitsPainter.GOLD : FINISH;
		paintGlow(graphics, color, age, finish.isPersonalBest() ? BEST_GLOW_MILLIS : FINISH_GLOW_MILLIS, width, height);
		paintSweep(graphics, color, age, width, height);
		if (finish.isPersonalBest())
		{
			paintSweep(graphics, color, age - SWEEP_MILLIS, width, height);
			paintConfetti(graphics, age, width, height);
		}
	}

	private static void paintGlow(Graphics2D graphics, Color color, long age, int duration, int width, int height)
	{
		if (age >= duration)
		{
			return;
		}
		double pulse = 0.65 + 0.35 * Math.cos(2 * Math.PI * age / PULSE_MILLIS);
		double fade = 1 - age / (double) duration;
		graphics.setStroke(new BasicStroke(1));
		for (int ring = 0; ring < 5; ring++)
		{
			graphics.setColor(withAlpha(color, (int) (230 * pulse * fade * (5 - ring) / 5)));
			graphics.drawRect(-ring, -ring, width - 1 + 2 * ring, height - 1 + 2 * ring);
		}
	}

	private static void paintSweep(Graphics2D graphics, Color color, long age, int width, int height)
	{
		if (age < 0 || age >= SWEEP_MILLIS)
		{
			return;
		}
		int right = (int) ((width + SWEEP_WIDTH) * age / SWEEP_MILLIS);
		int left = right - SWEEP_WIDTH;
		int from = Math.max(0, left);
		int to = Math.min(width, right);
		graphics.setPaint(new GradientPaint(left, 0, withAlpha(color, 0), right, 0, withAlpha(color, 150)));
		graphics.fillRect(from, 0, to - from, height);
	}

	private static void paintConfetti(Graphics2D graphics, long age, int width, int height)
	{
		if (age >= CONFETTI_MILLIS)
		{
			return;
		}
		// The same seed on every frame gives each piece the same path.
		Random random = new Random(1);
		float seconds = age / 1000f;
		int alpha = (int) (255 * Math.min(1, 2 * (1 - age / (float) CONFETTI_MILLIS)));
		for (int i = 0; i < CONFETTI_COUNT; i++)
		{
			float speedX = (random.nextFloat() - 0.5f) * 260;
			float speedY = -60 - random.nextFloat() * 200;
			float spin = 4 + random.nextFloat() * 8;
			int x = Math.round(width / 2f + speedX * seconds);
			int y = Math.round(height - BANNER_HEIGHT + speedY * seconds + GRAVITY / 2 * seconds * seconds);
			int pieceHeight = 1 + Math.round(5 * Math.abs((float) Math.cos(spin * seconds)));
			graphics.setColor(withAlpha(CONFETTI[i % CONFETTI.length], alpha));
			graphics.fillRect(x, y, 4, pieceHeight);
		}
	}

	private static void drawCentered(Graphics2D graphics, String text, int baseline, int width, Color color)
	{
		SplitsPainter.drawLeft(graphics, text, (width - graphics.getFontMetrics().stringWidth(text)) / 2, baseline, color);
	}

	private static Color withAlpha(Color color, int alpha)
	{
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
	}
}
