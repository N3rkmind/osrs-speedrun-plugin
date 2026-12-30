package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class SplitGroupTest
{
	private static final GameEvent PLANT = GameEvent.interaction("Use", "Logavano seed -> Tithe patch");
	private static final GameEvent WATER = GameEvent.interaction("Water", "Logavano plant");
	private static final GameEvent HARVEST = GameEvent.interaction("Harvest", "Logavano plant");
	private static final Route FARM = createFarm(20, 40, 20);

	private static Route createFarm(int plants, int waters, int harvests)
	{
		List<GameEvent> events = new ArrayList<>(Collections.nCopies(plants, PLANT));
		events.addAll(Collections.nCopies(waters, WATER));
		events.addAll(Collections.nCopies(harvests, HARVEST));
		return Route.custom("farm", "Tithe Farm", events);
	}

	/** Does this many events, this many ticks apart. */
	private static CustomRun play(int count, int ticks)
	{
		CustomRun run = new CustomRun(FARM);
		for (GameEvent event : FARM.getEvents().subList(0, count))
		{
			run.update(event);
			for (int i = 0; i < ticks; i++)
			{
				run.tick();
			}
		}
		return run;
	}

	private static List<SplitGroup> group(CustomRun run, List<Split> comparison, SplitTimes times)
	{
		List<SplitRow> rows = SplitRows.build(run, FARM, comparison, Set.of(), TimeFormat.TICKS, times, List.of());
		return SplitGroup.build(rows, FARM.getStartEvent(), run.getPhase(), run.getSplits(), comparison, TimeFormat.TICKS, times);
	}

	@Test
	public void groupsRepeatedEvents()
	{
		List<SplitGroup> groups = group(new CustomRun(FARM), List.of(), SplitTimes.TOTAL);
		assertEquals(List.of("Planting", "Watering", "Harvesting"), groups.stream().map(SplitGroup::getName).collect(Collectors.toList()));
		assertEquals(List.of(20, 40, 20), groups.stream().map(SplitGroup::getSize).collect(Collectors.toList()));
		assertEquals(List.of(0, 0, 0), groups.stream().map(SplitGroup::getCount).collect(Collectors.toList()));
	}

	@Test
	public void timesAGroupAsOneSplit()
	{
		List<Split> slow = play(80, 6).getSplits();
		CustomRun run = play(30, 5);
		List<SplitGroup> alone = group(run, slow, SplitTimes.SEGMENT);
		assertTrue(alone.get(0).isDone());
		assertEquals(20, alone.get(0).getCount());
		assertEquals("95", alone.get(0).getTime());
		assertEquals("-19", alone.get(0).getDelta());
		assertTrue(alone.get(1).isCurrent());
		assertEquals(10, alone.get(1).getCount());
		assertEquals("240", alone.get(1).getTime());
		assertEquals("-10", alone.get(1).getDelta());
		assertEquals("", alone.get(2).getDelta());
		assertEquals("-29", group(run, slow, SplitTimes.TOTAL).get(1).getDelta());
		assertEquals(Integer.valueOf(120), alone.get(2).timeOf(slow));
		assertNull(alone.get(1).timeOf(run.getSplits()));
		assertEquals(95, alone.get(1).getStart(run.getSplits()));
	}

	@Test
	public void leavesShortSpeedrunsAlone()
	{
		CustomRun run = new CustomRun(Route.custom("lap", "Short", List.of(PLANT, PLANT, PLANT, WATER, WATER)));
		List<SplitRow> rows = SplitRows.build(run, Route.custom("lap", "Short", List.of(PLANT, PLANT, PLANT, WATER, WATER)), List.of(), Set.of(),
			TimeFormat.TICKS, SplitTimes.TOTAL, List.of());
		assertEquals(List.of(), SplitGroup.build(rows, PLANT.getKey(), run.getPhase(), List.of(), List.of(), TimeFormat.TICKS, SplitTimes.TOTAL));
	}

	@Test
	public void keepsTheLinesAroundTheCurrentOne()
	{
		List<GameEvent> events = new ArrayList<>();
		for (int i = 0; i < 20; i++)
		{
			events.addAll(List.of(PLANT, WATER));
		}
		Route route = Route.custom("mixed", "Mixed", events);
		CustomRun run = new CustomRun(route);
		events.subList(0, 21).forEach(run::update);
		List<SplitRow> rows = SplitRows.build(run, route, List.of(), Set.of(), TimeFormat.TICKS, SplitTimes.TOTAL, List.of());
		List<SplitGroup> groups = SplitGroup.build(rows, route.getStartEvent(), run.getPhase(), run.getSplits(), List.of(), TimeFormat.TICKS, SplitTimes.TOTAL);
		assertEquals(39, groups.size());
		List<SplitGroup> kept = SplitGroup.aroundCurrent(groups, run.getPhase());
		assertEquals(SplitGroup.MAX_LINES, kept.size());
		assertTrue(kept.stream().anyMatch(SplitGroup::isCurrent));
		assertFalse(kept.get(0).isCurrent());
	}
}
