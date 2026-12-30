package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.IntStream;
import net.runelite.client.ui.FontManager;
import org.junit.Test;

public class FocusPainterTest
{
	@Test
	public void comparesTheSplitWithThePersonalBest()
	{
		assertEquals("0:33.6 left to match PB", FocusPainter.describe(TimeFormat.TIME, 135, 191, 221, true));
		assertEquals("0:15.0 to match average", FocusPainter.describe(TimeFormat.TIME, 196, 191, 221, true));
		assertEquals("0:00.0 to match average", FocusPainter.describe(TimeFormat.TIME, 221, 191, 221, true));
		assertEquals("+18.6 over your PB", FocusPainter.describe(TimeFormat.TIME, 222, 191, 221, true));
		assertEquals("+3.0 over your PB", FocusPainter.describe(TimeFormat.TIME, 196, 191, null, true));
		assertEquals("-0.6 vs PB", FocusPainter.describe(TimeFormat.TIME, 190, 191, 221, false));
		assertEquals("Time to beat", FocusPainter.describe(TimeFormat.TIME, null, 191, 221, false));
		assertEquals("No personal best yet", FocusPainter.describe(TimeFormat.TIME, 190, null, null, true));
	}

	@Test
	public void findsTheClickedLineOfTheList()
	{
		int height = FocusPainter.listHeight(3);
		assertEquals(-1, FocusPainter.rowAt(0, 3));
		assertEquals(0, FocusPainter.rowAt(2, 3));
		assertEquals(1, FocusPainter.rowAt(height / 2, 3));
		assertEquals(2, FocusPainter.rowAt(height - 3, 3));
		assertEquals(-1, FocusPainter.rowAt(height - 1, 3));
	}

	@Test
	public void tellsHowGoodATimeIsByItsColor()
	{
		SplitHistory history = new SplitHistory(List.of(110, 120, 160), List.of(), 100);
		assertEquals(130, history.getAverage());
		assertEquals(Outcome.BEST, history.getOutcome(100));
		assertEquals(Outcome.FASTER, history.getOutcome(110));
		assertEquals(Outcome.FASTER, history.getOutcome(130));
		assertEquals(Outcome.SLOWER, history.getOutcome(160));
	}

	@Test
	public void showsTheTotalOfEachRun()
	{
		List<Split> slow = List.of(new Split("BLUE", 100), new Split("CHEST", 250));
		List<Split> fast = List.of(new Split("BLUE", 90).asMissed(), new Split("CHEST", 200));
		assertEquals(new SplitHistory(List.of(250, 200), List.of(slow, fast), 200), SplitHistory.ofRuns(List.of(slow, fast), fast));
		assertEquals(new SplitHistory(List.of(), List.of(), null), SplitHistory.ofRuns(List.of(), List.of()));
	}

	@Test
	public void keepsTheWidthOfARunningTime()
	{
		Graphics2D graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		for (Font font : List.of(FontManager.getRunescapeFont(), FontManager.getRunescapeSmallFont(), FontManager.getRunescapeBoldFont().deriveFont(48f)))
		{
			graphics.setFont(font);
			assertEquals(1, IntStream.range(0, 1000).map(ticks -> SplitsPainter.timeWidth(graphics, TimeFormat.TIME.ticks(ticks))).distinct().count());
		}
		graphics.dispose();
	}
}
