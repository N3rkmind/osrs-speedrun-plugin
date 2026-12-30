package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import java.util.List;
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
	public void showsTheTotalOfEachRun()
	{
		List<Split> slow = List.of(new Split("BLUE", 100), new Split("CHEST", 250));
		List<Split> fast = List.of(new Split("BLUE", 90).asMissed(), new Split("CHEST", 200));
		assertEquals(new SplitHistory(List.of(250, 200), 200), SplitHistory.ofRuns(List.of(slow, fast), fast));
		assertEquals(new SplitHistory(List.of(), null), SplitHistory.ofRuns(List.of(), List.of()));
	}

	@Test
	public void shortensTheNamesOfTheGame()
	{
		assertEquals("Path of Scabaras", shorten("Quick-Enter Path of Scabaras"));
		assertEquals("2. Path of Het", shorten("2. Quick-Enter Path of Het"));
		assertEquals("Tumeken start", shorten("Tumeken's Warden fight started"));
		assertEquals("Elidinis start", shorten("Elidinis' Warden fight started"));
		assertEquals("Begin Osmumten", shorten("Begin Osmumten"));
	}

	private static String shorten(String name)
	{
		return FocusPainter.getShortName(new Step("0", name, null));
	}
}
