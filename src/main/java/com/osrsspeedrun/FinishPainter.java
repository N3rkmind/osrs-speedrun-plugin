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
 * Draws the end of a run around the timer, in gold for a personal best. See {@link FinishEffect}.
 */
@UtilityClass
class FinishPainter
{
	static final int BANNER_HEIGHT = 46;
	static final int COUNTDOWN_HEIGHT = 5;

	private static final int SWEEP_MILLIS = 900;
	private static final int SLOW_SWEEP_MILLIS = 1800;
	private static final int SWEEP_HEIGHT = 70;
	private static final int POP_MILLIS = 350;
	private static final int BUMP_MILLIS = 500;
	/** How much larger the timer is at the top of the bump. */
	private static final double BUMP = 0.06;
	private static final int SLOWER_GLOW_MILLIS = 1200;
	private static final int FASTER_GLOW_MILLIS = 2400;
	private static final int BEST_GLOW_MILLIS = 8000;
	private static final int PULSE_MILLIS = 1200;
	/** The light that rises over the timer. */
	private static final int RISE_MILLIS = 600;
	private static final int RISE_HEIGHT = 60;
	private static final int BEST_RISES = 3;
	private static final int LINES_MILLIS = 1800;
	private static final int BEST_LINES_MILLIS = 4500;
	/** How far the lines shoot out above the timer. */
	private static final int LINES_ABOVE = 40;
	/** The lines are made of blocks, with a gap between them. */
	private static final int BLOCK = 4;

	/**
	 * Makes what is drawn next grow and shrink back once, around its middle, unless the run is a personal best.
	 *
	 * @param height that of the timer with everything under it
	 */
	static void bump(Graphics2D graphics, Finish finish, FinishEffect effect, int width, int height)
	{
		if (effect == FinishEffect.NONE || !finish.isCounted() || finish.isPersonalBest())
		{
			return;
		}
		double scale = getBump(finish.getAgeMillis());
		graphics.translate(width / 2.0, height / 2.0);
		graphics.scale(scale, scale);
		graphics.translate(-width / 2.0, -height / 2.0);
	}

	static double getBump(long age)
	{
		return age <= 0 || age >= BUMP_MILLIS ? 1 : 1 + BUMP * Math.sin(Math.PI * age / BUMP_MILLIS);
	}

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
		String title = getTitle(finish);
		float room = (width - 6) / (float) graphics.getFontMetrics(font).stringWidth(title);
		graphics.setFont(font.deriveFont(font.getSize2D() * Math.min(1 + pop, Math.max(1, room))));
		drawCentered(graphics, title, y + 20, width, color);
		graphics.setFont(FontManager.getRunescapeFont());
		drawCentered(graphics, SplitsPainter.fit(graphics, finish.getDetail(), width - 8), y + 38, width, Color.WHITE);
	}

	private static String getTitle(Finish finish)
	{
		if (!finish.isCounted())
		{
			return "Not counted";
		}
		switch (finish.getOutcome())
		{
			case BEST:
				return "NEW PERSONAL BEST!";
			case FASTER:
				return "Better than average!";
			default:
				return "Run complete";
		}
	}

	static Color getColor(Finish finish)
	{
		return finish.isCounted() ? finish.getOutcome().getColor() : SplitsPainter.BEHIND;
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
	static void paintEffects(Graphics2D graphics, Finish finish, FinishEffect effect, int width, int height)
	{
		if (effect == FinishEffect.NONE)
		{
			return;
		}
		long age = finish.getAgeMillis();
		Outcome outcome = finish.getOutcome();
		Color color = outcome.getColor();
		boolean best = outcome == Outcome.BEST;
		if (outcome == Outcome.SLOWER)
		{
			paintGlow(graphics, color, 120, age, SLOWER_GLOW_MILLIS, width, height);
			paintSweep(graphics, color, 70, age, SWEEP_MILLIS, width, height);
		}
		else if (outcome == Outcome.FASTER)
		{
			paintGlow(graphics, color, 150, age, FASTER_GLOW_MILLIS, width, height);
			paintSweep(graphics, color, 130, age, SLOW_SWEEP_MILLIS, width, height);
		}
		else
		{
			paintGlow(graphics, color, 230, age, BEST_GLOW_MILLIS, width, height);
			for (int i = 0; i < BEST_RISES; i++)
			{
				paintRise(graphics, color, age - i * RISE_MILLIS, width, height);
			}
		}
		if (effect == FinishEffect.SPEED_LINES)
		{
			if (best)
			{
				paintSpeedLines(graphics, color, age, BEST_LINES_MILLIS, 35, width, height);
			}
			else
			{
				paintSpeedLines(graphics, color, age, LINES_MILLIS, outcome == Outcome.FASTER ? 24 : 14, width, height);
			}
		}
	}

	private static void paintGlow(Graphics2D graphics, Color color, int strength, long age, int duration, int width, int height)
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
			graphics.setColor(withAlpha(color, (int) (strength * pulse * fade * (5 - ring) / 5)));
			graphics.drawRect(-ring, -ring, width - 1 + 2 * ring, height - 1 + 2 * ring);
		}
	}

	/** Draws a light that goes down over the timer once. */
	private static void paintSweep(Graphics2D graphics, Color color, int strength, long age, int duration, int width, int height)
	{
		if (age >= duration)
		{
			return;
		}
		int bottom = (int) ((height + SWEEP_HEIGHT) * age / duration);
		int top = bottom - SWEEP_HEIGHT;
		int from = Math.max(0, top);
		int to = Math.min(height, bottom);
		graphics.setPaint(new GradientPaint(0, top, withAlpha(color, 0), 0, bottom, withAlpha(color, strength)));
		graphics.fillRect(0, from, width, to - from);
	}

	private static void paintRise(Graphics2D graphics, Color color, long age, int width, int height)
	{
		if (age < 0 || age >= RISE_MILLIS)
		{
			return;
		}
		int top = height - (int) ((height + RISE_HEIGHT) * age / RISE_MILLIS);
		int from = Math.max(0, top);
		int to = Math.min(height, top + RISE_HEIGHT);
		graphics.setPaint(new GradientPaint(0, top, withAlpha(color, 170), 0, top + RISE_HEIGHT, withAlpha(color, 0)));
		graphics.fillRect(0, from, width, to - from);
		if (top >= 0)
		{
			graphics.setColor(withAlpha(Color.WHITE, 200));
			graphics.fillRect(0, top, width, 2);
		}
	}

	/** Lines of blocks that shoot up over the timer and out of it, again and again until the time is over. */
	private static void paintSpeedLines(Graphics2D graphics, Color color, long age, int duration, int count, int width, int height)
	{
		if (age >= duration)
		{
			return;
		}
		// The same seed on every frame gives each line the same path.
		Random random = new Random(1);
		float fade = Math.min(1, 3 * (1 - age / (float) duration));
		for (int i = 0; i < count; i++)
		{
			int x = random.nextInt(Math.max(1, width / 3)) * 3;
			int blocks = 4 + random.nextInt(9);
			int length = blocks * (BLOCK + 1);
			float speed = 0.25f + random.nextFloat() * 0.35f;
			int way = height + LINES_ABOVE + length;
			float done = age * speed - random.nextInt(way);
			if (done < 0)
			{
				continue;
			}
			int head = height - (int) (done % way);
			for (int block = 0; block < blocks; block++)
			{
				int y = head + block * (BLOCK + 1);
				if (y + BLOCK > height || y < -LINES_ABOVE)
				{
					continue;
				}
				// Above the timer they dissolve.
				float above = y < 0 ? 1 + y / (float) LINES_ABOVE : 1;
				int alpha = (int) (230 * fade * above * (blocks - block) / blocks);
				graphics.setColor(withAlpha(block == 0 ? Color.WHITE : color, alpha));
				graphics.fillRect(x, y, 2, BLOCK);
			}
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
