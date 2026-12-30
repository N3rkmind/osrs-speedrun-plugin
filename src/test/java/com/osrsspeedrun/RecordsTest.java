package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

public class RecordsTest
{
	private static final Rooms ROOMS = new Rooms(Route.MOONS);

	private static String key(List<Split> splits, int position)
	{
		return Records.segmentKey(position, splits.get(position).getStep());
	}

	private static List<String> keys(int first, List<Step> steps)
	{
		List<String> keys = new ArrayList<>();
		steps.forEach(step -> keys.add(Records.segmentKey(first + keys.size(), step.getId())));
		return keys;
	}

	private static List<Split> splits(int blood, int blue, int eclipse)
	{
		return List.of(new Split(Step.BLOOD.getId(), blood), new Split(Step.BLUE.getId(), blue), new Split(Step.ECLIPSE.getId(), eclipse),
			new Split(Step.CHEST.getId(), eclipse + 10));
	}

	@Test
	public void keepsOnlyTheFastestRun()
	{
		Records records = new Records();
		assertTrue(records.addRun(splits(100, 200, 300), Records.MAX_HISTORY));
		assertFalse(records.addRun(splits(90, 200, 300), Records.MAX_HISTORY));
		assertTrue(records.addRun(splits(110, 210, 299), Records.MAX_HISTORY));
		assertEquals(splits(110, 210, 299), records.getPersonalBest());
	}

	@Test
	public void setsTheTimesOfAnEarlierVersionApart()
	{
		Gson gson = new Gson();
		// Saved before there were versions.
		Records records = gson.fromJson("{\"personalBest\":[{\"moon\":\"0:LAP:Old\",\"ticks\":60}],"
			+ "\"history\":[[{\"moon\":\"0:LAP:Old\",\"ticks\":60}]],\"bestSegments\":{\"0:0:LAP:Old\":60}}", Records.class);
		records.update(1);
		assertEquals(1, records.getPersonalBest().size());
		assertEquals(List.of(), records.getOutdated());

		// The old step does not fit the new route.
		assertFalse(records.isValid(Route.MOONS));
		records.update(2);
		records = gson.fromJson(gson.toJson(records), Records.class);
		records.update(2);
		assertTrue(records.isValid(Route.MOONS));
		assertEquals(List.of(), records.getPersonalBest());
		assertEquals(List.of(), records.getHistory(5));
		assertEquals(1, records.getOutdated().size());
		assertEquals(1, records.getOutdated().get(0).getVersion());
		assertEquals(60, records.getOutdated().get(0).getPersonalBest().get(0).getTicks());

		// Without any time there is nothing to keep.
		records.update(3);
		assertEquals(1, records.getOutdated().size());
	}

	@Test
	public void keepsOnlyAsManyRunsAsChosenAndTheBest()
	{
		// Saved when more runs were kept.
		List<List<Split>> saved = new ArrayList<>();
		for (int run = 0; run < 50; run++)
		{
			saved.add(splits(100, 200, 300 + run));
		}
		Gson gson = new Gson();
		Records records = gson.fromJson("{\"personalBest\":" + gson.toJson(saved.get(0)) + ",\"history\":" + gson.toJson(saved) + "}", Records.class);
		assertTrue(records.isValid(Route.MOONS));
		assertEquals(saved.subList(25, 50), records.getHistory(50));

		assertFalse(records.addRun(splits(100, 200, 400), 12));
		records = gson.fromJson(gson.toJson(records), Records.class);
		// Choosing more again does not bring the older ones back.
		assertEquals(12, records.getHistory(25).size());
		assertEquals(saved.get(39), records.getHistory(25).get(0));
		assertEquals(List.of(splits(100, 200, 400)), records.getHistory(1));
		assertEquals(saved.get(0), records.getPersonalBest());

		assertFalse(records.addRun(splits(100, 200, 401), 25));
		assertEquals(13, records.getHistory(25).size());

		assertFalse(records.keepLast(13));
		assertTrue(records.keepLast(1));
		assertEquals(List.of(splits(100, 200, 401)), records.getHistory(25));
		assertEquals(saved.get(0), records.getPersonalBest());
	}

	@Test
	public void keepsTheFastestSegments()
	{
		Records records = new Records();
		assertTrue(records.addSegment(splits(100, 200, 300), 1, key(splits(100, 200, 300), 1)));
		assertFalse(records.addSegment(splits(50, 150, 300), 1, key(splits(50, 150, 300), 1)));
		assertTrue(records.addSegment(splits(150, 249, 300), 1, key(splits(150, 249, 300), 1)));
	}

	@Test
	public void survivesSavingAndLoading()
	{
		Gson gson = new Gson();
		Records records = new Records();
		records.addRun(splits(100, 200, 300), Records.MAX_HISTORY);
		records.addSegment(splits(100, 200, 300), 0, key(splits(100, 200, 300), 0));

		Records loaded = gson.fromJson(gson.toJson(records), Records.class);
		assertTrue(loaded.isValid(Route.MOONS));
		assertEquals(records.getPersonalBest(), loaded.getPersonalBest());
		assertFalse(loaded.addSegment(splits(100, 200, 300), 0, key(splits(100, 200, 300), 0)));
	}

	@Test
	public void keepsARecordSavedBeforeTheChestWasAStepOnlyForComparison()
	{
		String saved = "{\"personalBest\":[{\"moon\":\"ECLIPSE\",\"ticks\":176},{\"moon\":\"BLUE\",\"ticks\":387},"
			+ "{\"moon\":\"BLOOD\",\"ticks\":616}],\"bestSegments\":{\"0:ECLIPSE\":146}}";
		Records records = new Gson().fromJson(saved, Records.class);
		assertTrue(records.isValid(Route.MOONS));
		assertFalse(records.hasPersonalBest(Route.MOONS));

		List<SplitRow> rows = SplitRows.build(new MoonsRun(), Route.MOONS, records.getPersonalBest(), Set.of(), TimeFormat.TIME, SplitTimes.TOTAL, List.of());
		assertEquals("6:09.6", rows.get(2).getTime());
		assertEquals("-", rows.get(3).getTime());

		assertTrue(records.addRun(splits(300, 600, 900), Records.MAX_HISTORY));
		assertTrue(records.hasPersonalBest(Route.MOONS));
	}

	@Test
	public void comparesRowsByPosition()
	{
		MoonsRun run = new MoonsRun();
		run.update(new MoonsState(null, false, EnumSet.noneOf(Moon.class), Map.of()));
		run.update(new MoonsState(Moon.ECLIPSE, false, EnumSet.noneOf(Moon.class), Map.of()));
		run.update(new MoonsState(Moon.ECLIPSE, false, EnumSet.of(Moon.ECLIPSE), Map.of()));

		List<SplitRow> rows = SplitRows.build(run, Route.MOONS, splits(6, 200, 300), Set.of(), TimeFormat.TIME, SplitTimes.TOTAL, List.of());
		assertEquals("Eclipse Moon", rows.get(0).getStep().getName());
		assertEquals("-3.0", rows.get(0).getDelta());
		assertEquals("Blood Moon", rows.get(1).getStep().getName());
		assertTrue(rows.get(1).isCurrent());
		assertEquals("2:00.0", rows.get(1).getTime());
		assertEquals("Blue Moon", rows.get(2).getStep().getName());
		assertEquals("Lunar Chest", rows.get(3).getStep().getName());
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

		DeltaGraph ahead = DeltaGraph.build(runAt(150, 80), comparison, Set.of(Step.ECLIPSE.getId()));
		assertEquals(List.of(new DeltaGraph.Point(80, -20, true, false), new DeltaGraph.Point(150, -20, false, true)), ahead.getPoints());
		assertEquals(310, ahead.getMaxTicks());
		assertEquals(20, ahead.getMaxDelta());

		DeltaGraph losingTime = DeltaGraph.build(runAt(230, 80), comparison, Set.of());
		assertEquals(new DeltaGraph.Point(230, 30, false, true), losingTime.getPoints().get(1));
		assertEquals(30, losingTime.getLatestDelta());

		assertFalse(DeltaGraph.build(runAt(10, 80), List.of(), Set.of()).isAvailable());
	}

	@Test
	public void showsEachSplitAlone()
	{
		MoonsRun run = runAt(150, 80);
		List<Split> comparison = splits(100, 190, 300);
		List<SplitRow> rows = SplitRows.build(run, Route.MOONS, comparison, Set.of(), TimeFormat.TICKS, SplitTimes.SEGMENT, List.of());
		assertEquals("80", rows.get(0).getTime());
		assertEquals("-20", rows.get(0).getDelta());
		assertEquals("90", rows.get(1).getTime());
		assertEquals("110", rows.get(2).getTime());
		assertEquals(Integer.valueOf(90), SplitRows.currentSegment(run, comparison));
	}

	@Test
	public void givesSegmentTimes()
	{
		MoonsRun run = runAt(150, 80);
		assertEquals(Integer.valueOf(-20), SplitRows.previousSegment(run, splits(100, 200, 300)));

		Records records = new Records();
		List<Step> remaining = List.of(Step.BLUE, Step.BLOOD);
		assertNull(records.getBestPossibleTime(run.getSplits(), 150, keys(run.getSplits().size(), remaining)));
		List<Split> best = List.of(new Split(Step.ECLIPSE.getId(), 70), new Split(Step.BLUE.getId(), 170), new Split(Step.BLOOD.getId(), 250));
		records.addSegment(best, 1, key(best, 1));
		records.addSegment(best, 2, key(best, 2));
		assertEquals(Integer.valueOf(260), records.getBestPossibleTime(run.getSplits(), 150, keys(run.getSplits().size(), remaining)));
		assertNull(records.getSumOfBest(keys(0, List.of(Step.ECLIPSE, Step.BLUE, Step.BLOOD))));
		records.addSegment(best, 0, key(best, 0));
		assertEquals(Integer.valueOf(250), records.getSumOfBest(keys(0, List.of(Step.ECLIPSE, Step.BLUE, Step.BLOOD))));
		assertEquals(Integer.valueOf(280), records.getBestPossibleTime(run.getSplits(), 200, keys(run.getSplits().size(), remaining)));
	}

	@Test
	public void keepsTheLastRunsForEachSplit()
	{
		Records records = new Records();
		List<Split> best = splits(90, 180, 270);
		records.addRun(best, Records.MAX_HISTORY);
		for (int run = 1; run <= Records.MAX_HISTORY + 1; run++)
		{
			records.addRun(splits(100, 200 + run, 300), Records.MAX_HISTORY);
		}
		assertEquals(Records.MAX_HISTORY, records.getHistory(100).size());

		SplitHistory history = SplitHistory.of(Step.BLUE, records.getHistory(3), records.getPersonalBest());
		assertEquals(List.of(124, 125, 126), history.getTimes());
		assertEquals(124, history.getBest());
		assertEquals(125, history.getAverage());

		// The personal best is no longer among the last runs, but it is never lost.
		assertFalse(records.getHistory(Records.MAX_HISTORY).contains(best));
		assertEquals(best, records.getPersonalBest());
		assertEquals(Integer.valueOf(90), history.getPersonalBest());
	}

	@Test
	public void comparesWithTheChosenRun()
	{
		Records records = new Records();
		records.addRun(splits(100, 200, 300), Records.MAX_HISTORY);
		records.addRun(splits(110, 210, 310), Records.MAX_HISTORY);
		assertEquals(splits(100, 200, 300), records.getComparison(ComparisonSource.PERSONAL_BEST, 5, ROOMS));
		assertEquals(splits(110, 210, 310), records.getComparison(ComparisonSource.LAST_RUN, 5, ROOMS));
		assertEquals(splits(105, 205, 305), records.getComparison(ComparisonSource.AVERAGE, 5, ROOMS));
		assertEquals(splits(110, 210, 310), records.getComparison(ComparisonSource.AVERAGE, 1, ROOMS));
		assertTrue(new Records().getComparison(ComparisonSource.AVERAGE, 5, ROOMS).isEmpty());
	}

	@Test
	public void comparesEachMoonWithItself()
	{
		List<Split> best = splits(100, 250, 300);
		List<Split> arranged = MoonsRun.arrange(best, List.of("ECLIPSE", "BLOOD", "BLUE", "CHEST"));
		assertEquals(List.of(new Split("ECLIPSE", 50), new Split("BLOOD", 150), new Split("BLUE", 300), new Split("CHEST", 310)), arranged);
		assertEquals(best, MoonsRun.arrange(arranged, List.of("BLOOD", "BLUE", "ECLIPSE", "CHEST")));

		// A record without the chest stays usable.
		assertEquals(arranged.subList(0, 3), MoonsRun.arrange(best.subList(0, 3), List.of("ECLIPSE", "BLOOD", "BLUE", "CHEST")));
		assertTrue(MoonsRun.arrange(List.of(), List.of("ECLIPSE")).isEmpty());
	}

	@Test
	public void averagesEachMoonWithItself()
	{
		Records records = new Records();
		records.addRun(splits(100, 250, 300), Records.MAX_HISTORY);
		records.addRun(List.of(new Split("ECLIPSE", 70), new Split("BLOOD", 190), new Split("BLUE", 320), new Split("CHEST", 340)), Records.MAX_HISTORY);
		assertEquals(List.of(new Split("ECLIPSE", 60), new Split("BLOOD", 170), new Split("BLUE", 310), new Split("CHEST", 325)),
			records.getComparison(ComparisonSource.AVERAGE, 5, ROOMS));
		assertEquals(splits(100, 250, 300), records.getPersonalBest());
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

	@Test
	public void takesBackAnOlderRun()
	{
		Records records = new Records();
		List<Split> best = List.of(new Split("ECLIPSE", 90), new Split("BLUE", 200));
		List<Split> middle = List.of(new Split("ECLIPSE", 100), new Split("BLUE", 210));
		List<Split> last = List.of(new Split("ECLIPSE", 100), new Split("BLUE", 230));
		List.of(best, middle, last).forEach(run -> records.addRun(run, Records.MAX_HISTORY));
		records.removeRun(best::equals, ROOMS);
		assertEquals(List.of(middle, last), records.getHistory(5));
		assertEquals(middle, records.getPersonalBest());
		// It is not there anymore.
		records.removeRun(best::equals, ROOMS);
		assertEquals(List.of(middle, last), records.getHistory(5));
	}

	@Test
	public void takesBackAWrongTime()
	{
		Records records = new Records();
		List<Split> good = List.of(new Split("ECLIPSE", 100), new Split("BLUE", 210));
		List<Split> wrong = List.of(new Split("ECLIPSE", 10), new Split("BLUE", 130));
		for (List<Split> run : List.of(good, wrong))
		{
			records.addSegment(run, 0, key(run, 0));
			records.addSegment(run, 1, key(run, 1));
			records.addRun(run, Records.MAX_HISTORY);
		}
		assertEquals(wrong, records.getPersonalBest());

		records.removeRun(any -> true, ROOMS);
		assertEquals(good, records.getPersonalBest());
		assertEquals(List.of(good), records.getHistory(5));
		assertEquals(Integer.valueOf(210), records.getSumOfBest(keys(0, List.of(Step.ECLIPSE, Step.BLUE))));

		records.removeRun(any -> true, ROOMS);
		assertTrue(records.getPersonalBest().isEmpty());
		assertNull(records.getSumOfBest(keys(0, List.of(Step.ECLIPSE))));
	}
}
