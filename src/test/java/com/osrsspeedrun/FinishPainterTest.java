package com.osrsspeedrun;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class FinishPainterTest
{
	@Test
	public void growsAndShrinksBackOnce()
	{
		assertEquals(1, FinishPainter.getBump(0), 0);
		assertTrue(FinishPainter.getBump(125) > 1);
		assertTrue(FinishPainter.getBump(250) > FinishPainter.getBump(125));
		assertTrue(FinishPainter.getBump(375) < FinishPainter.getBump(250));
		assertEquals(1, FinishPainter.getBump(500), 0);
		assertEquals(1, FinishPainter.getBump(10_000), 0);
	}

	@Test
	public void bumpsUnlessItIsAPersonalBest()
	{
		assertTrue(getScale(Outcome.SLOWER, true, FinishEffect.LIGHT) > 1);
		assertEquals(1, getScale(Outcome.SLOWER, true, FinishEffect.NONE), 0);
		assertEquals(1, getScale(Outcome.SLOWER, false, FinishEffect.LIGHT), 0);
		assertTrue(getScale(Outcome.FASTER, true, FinishEffect.LIGHT) > 1);
		assertEquals(1, getScale(Outcome.BEST, true, FinishEffect.LIGHT), 0);
	}

	private static double getScale(Outcome outcome, boolean counted, FinishEffect effect)
	{
		Graphics2D graphics = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB).createGraphics();
		FinishPainter.bump(graphics, new Finish(System.nanoTime() - 200_000_000L, outcome, counted, ""), effect, 100, 100);
		return graphics.getTransform().getScaleX();
	}
}
