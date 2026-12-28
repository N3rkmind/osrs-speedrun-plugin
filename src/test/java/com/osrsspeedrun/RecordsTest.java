package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class RecordsTest
{
	private static List<Split> splits(int blood, int blue, int eclipse)
	{
		return List.of(new Split(Step.BLOOD, blood), new Split(Step.BLUE, blue), new Split(Step.ECLIPSE, eclipse),
			new Split(Step.CHEST, eclipse + 10));
	}

	@Test
	public void keepsOnlyTheFastestRun()
	{
		Records records = new Records();
		assertTrue(records.addRun(splits(100, 200, 300)));
		assertFalse(records.addRun(splits(90, 200, 300)));
		assertTrue(records.addRun(splits(110, 210, 299)));
		assertEquals(splits(110, 210, 299), records.getPersonalBest());
	}

	@Test
	public void keepsTheFastestSegments()
	{
		Records records = new Records();
		assertTrue(records.addSegment(splits(100, 200, 300), 1));
		assertFalse(records.addSegment(splits(50, 150, 300), 1));
		assertTrue(records.addSegment(splits(150, 249, 300), 1));
	}

	@Test
	public void survivesSavingAndLoading()
	{
		Gson gson = new Gson();
		Records records = new Records();
		records.addRun(splits(100, 200, 300));
		records.addSegment(splits(100, 200, 300), 0);

		Records loaded = gson.fromJson(gson.toJson(records), Records.class);
		assertTrue(loaded.isValid());
		assertEquals(records.getPersonalBest(), loaded.getPersonalBest());
		assertFalse(loaded.addSegment(splits(100, 200, 300), 0));
	}

	@Test
	public void keepsARecordSavedBeforeTheChestWasAStepOnlyForComparison()
	{
		String saved = "{\"personalBest\":[{\"moon\":\"ECLIPSE\",\"ticks\":176},{\"moon\":\"BLUE\",\"ticks\":387},"
			+ "{\"moon\":\"BLOOD\",\"ticks\":616}],\"bestSegments\":{\"0:ECLIPSE\":146}}";
		Records records = new Gson().fromJson(saved, Records.class);
		assertTrue(records.isValid());
		assertFalse(records.hasPersonalBest());

		List<SplitRow> rows = SplitRows.build(new MoonsRun(), records.getPersonalBest(), EnumSet.noneOf(Step.class));
		assertEquals("6:09.6", rows.get(2).getTime());
		assertEquals("-", rows.get(3).getTime());

		assertTrue(records.addRun(splits(300, 600, 900)));
		assertTrue(records.hasPersonalBest());
	}

	@Test
	public void comparesRowsByPosition()
	{
		MoonsRun run = new MoonsRun();
		run.update(new MoonsState(null, false, EnumSet.noneOf(Moon.class), Map.of()));
		run.update(new MoonsState(Moon.ECLIPSE, false, EnumSet.noneOf(Moon.class), Map.of()));
		run.update(new MoonsState(Moon.ECLIPSE, false, EnumSet.of(Moon.ECLIPSE), Map.of()));

		List<SplitRow> rows = SplitRows.build(run, splits(6, 200, 300), EnumSet.noneOf(Step.class));
		assertEquals("Eclipse Moon", rows.get(0).getName());
		assertEquals("-3.0", rows.get(0).getDelta());
		assertEquals("Blood Moon", rows.get(1).getName());
		assertTrue(rows.get(1).isCurrent());
		assertEquals("2:00.0", rows.get(1).getTime());
		assertEquals("Blue Moon", rows.get(2).getName());
		assertEquals("Lunar Chest", rows.get(3).getName());
	}

	@Test
	public void formatsTimes()
	{
		assertEquals("0:00.6", TimeFormat.ticks(1));
		assertEquals("6:00.0", TimeFormat.ticks(600));
		assertEquals("1:00:00.0", TimeFormat.ticks(6000));
		assertEquals("+0.6", TimeFormat.delta(1));
		assertEquals("-1:00.0", TimeFormat.delta(-100));
	}
}
