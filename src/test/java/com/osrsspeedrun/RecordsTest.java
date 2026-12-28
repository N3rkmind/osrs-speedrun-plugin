package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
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

		List<SplitRow> rows = SplitRows.build(new MoonsRun(), records.getPersonalBest(), EnumSet.noneOf(Step.class), TimeFormat.TIME);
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

		List<SplitRow> rows = SplitRows.build(run, splits(6, 200, 300), EnumSet.noneOf(Step.class), TimeFormat.TIME);
		assertEquals("Eclipse Moon", rows.get(0).getStep().getDisplayName());
		assertEquals("-3.0", rows.get(0).getDelta());
		assertEquals("Blood Moon", rows.get(1).getStep().getDisplayName());
		assertTrue(rows.get(1).isCurrent());
		assertEquals("2:00.0", rows.get(1).getTime());
		assertEquals("Blue Moon", rows.get(2).getStep().getDisplayName());
		assertEquals("Lunar Chest", rows.get(3).getStep().getDisplayName());
	}

	private static MoonsRun runAt(int ticks, int eclipseKill)
	{
		MoonsRun run = new MoonsRun();
		run.update(new MoonsState(null, false, EnumSet.noneOf(Moon.class), Map.of()));
		run.update(new MoonsState(Moon.ECLIPSE, false, EnumSet.noneOf(Moon.class), Map.of()));
		for (int tick = 1; tick <= ticks; tick++)
		{
			EnumSet<Moon> defeated = tick < eclipseKill ? EnumSet.noneOf(Moon.class) : EnumSet.of(Moon.ECLIPSE);
			run.update(new MoonsState(null, true, defeated, Map.of()));
		}
		return run;
	}

	@Test
	public void graphFollowsTheGapToTheComparison()
	{
		List<Split> comparison = splits(100, 200, 300);

		DeltaGraph ahead = DeltaGraph.build(runAt(150, 80), comparison, EnumSet.of(Step.ECLIPSE));
		assertEquals(List.of(new DeltaGraph.Point(80, -20, true, false), new DeltaGraph.Point(150, -20, false, true)), ahead.getPoints());
		assertEquals(310, ahead.getMaxTicks());
		assertEquals(20, ahead.getMaxDelta());

		DeltaGraph losingTime = DeltaGraph.build(runAt(230, 80), comparison, EnumSet.noneOf(Step.class));
		assertEquals(new DeltaGraph.Point(230, 30, false, true), losingTime.getPoints().get(1));
		assertEquals(30, losingTime.getLatestDelta());

		assertFalse(DeltaGraph.build(runAt(10, 80), List.of(), EnumSet.noneOf(Step.class)).isAvailable());
	}

	@Test
	public void givesSegmentTimes()
	{
		MoonsRun run = runAt(150, 80);
		assertEquals(Integer.valueOf(-20), SplitRows.previousSegment(run, splits(100, 200, 300)));

		Records records = new Records();
		List<Step> remaining = List.of(Step.BLUE, Step.BLOOD);
		assertNull(records.getBestPossibleTime(run.getSplits(), 150, remaining));
		List<Split> best = List.of(new Split(Step.ECLIPSE, 70), new Split(Step.BLUE, 170), new Split(Step.BLOOD, 250));
		records.addSegment(best, 1);
		records.addSegment(best, 2);
		assertEquals(Integer.valueOf(260), records.getBestPossibleTime(run.getSplits(), 150, remaining));
		assertEquals(Integer.valueOf(280), records.getBestPossibleTime(run.getSplits(), 200, remaining));
	}

	@Test
	public void keepsTheLastRunsForEachSplit()
	{
		Records records = new Records();
		List<Split> best = splits(90, 180, 270);
		records.addRun(best);
		for (int run = 1; run <= Records.MAX_HISTORY + 1; run++)
		{
			records.addRun(splits(100, 200 + run, 300));
		}
		assertEquals(Records.MAX_HISTORY, records.getHistory(100).size());

		SplitHistory history = SplitHistory.of(Step.BLUE, records.getHistory(3), records.getPersonalBest());
		assertEquals(List.of(149, 150, 151), history.getTimes());
		assertEquals(149, history.getBest());
		assertEquals(150, history.getAverage());

		// The personal best is no longer among the last runs, but it is never lost.
		assertFalse(records.getHistory(Records.MAX_HISTORY).contains(best));
		assertEquals(best, records.getPersonalBest());
		assertEquals(Integer.valueOf(90), history.getPersonalBest());
	}

	@Test
	public void comparesWithTheChosenRun()
	{
		Records records = new Records();
		records.addRun(splits(100, 200, 300));
		records.addRun(splits(110, 210, 310));
		assertEquals(splits(100, 200, 300), records.getComparison(ComparisonSource.PERSONAL_BEST));
		assertEquals(splits(110, 210, 310), records.getComparison(ComparisonSource.LAST_RUN));
	}

	@Test
	public void formatsTimes()
	{
		assertEquals("0:00.6", TimeFormat.TIME.ticks(1));
		assertEquals("6:00.0", TimeFormat.TIME.ticks(600));
		assertEquals("1:00:00.0", TimeFormat.TIME.ticks(6000));
		assertEquals("+0.6", TimeFormat.TIME.delta(1));
		assertEquals("-1:00.0", TimeFormat.TIME.delta(-100));

		assertEquals("162", TimeFormat.TICKS.ticks(162));
		assertEquals("-14", TimeFormat.TICKS.delta(-14));
		assertEquals("+9", TimeFormat.TICKS.delta(9));
	}
}
