package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class FocusPainterTest
{
	@Test
	public void comparesTheSplitWithThePersonalBest()
	{
		assertEquals("0:33.6 left to match PB", FocusPainter.describe(TimeFormat.TIME, 135, 191, true));
		assertEquals("+3.0 over your PB", FocusPainter.describe(TimeFormat.TIME, 196, 191, true));
		assertEquals("-0.6 vs PB", FocusPainter.describe(TimeFormat.TIME, 190, 191, false));
		assertEquals("Time to beat", FocusPainter.describe(TimeFormat.TIME, null, 191, false));
		assertEquals("No personal best yet", FocusPainter.describe(TimeFormat.TIME, 190, null, true));
	}
}
