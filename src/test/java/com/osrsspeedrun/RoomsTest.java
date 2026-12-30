package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class RoomsTest
{
	private static final Map<String, String> BOSSES = Map.of("Crondis", "Zebak", "Scabaras", "Kephri", "Het", "Akkha", "Apmeken", "Ba-Ba");
	/** How long each path and its boss take, in ticks. */
	private static final Map<String, List<Integer>> TIMES = Map.of("Crondis", List.of(10, 100), "Scabaras", List.of(20, 200),
		"Het", List.of(30, 300), "Apmeken", List.of(40, 400));
	private static final List<String> USUAL = List.of("Crondis", "Scabaras", "Het", "Apmeken");
	private static final List<String> OTHER = List.of("Scabaras", "Apmeken", "Crondis", "Het");

	private static final GameEvent BEGIN = GameEvent.interaction("Begin", "Osmumten");
	private static final GameEvent COUNT = new GameEvent(GameEvent.Category.KILL_COUNT, "Tombs of Amascut KC");
	private static final Route RAID = createRaid();

	private static GameEvent path(String name)
	{
		return GameEvent.interaction("Quick-Enter", "Path of " + name);
	}

	private static GameEvent fight(String name)
	{
		return new GameEvent(GameEvent.Category.START, name + " fight started");
	}

	private static Route createRaid()
	{
		List<GameEvent> events = new ArrayList<>();
		USUAL.forEach(name ->
		{
			events.add(path(name));
			events.add(fight(BOSSES.get(name)));
		});
		events.addAll(List.of(BEGIN, fight("Elidinis' Warden"), fight("Tumeken's Warden"), COUNT));
		return Route.custom("id", "Toa", events);
	}

	private static void ticks(CustomRun run, int count)
	{
		for (int i = 0; i < count; i++)
		{
			run.tick();
		}
	}

	private static CustomRun play(List<String> order)
	{
		CustomRun run = new CustomRun(RAID);
		for (String name : order)
		{
			assertEquals(name.equals(order.get(0)) ? Run.Event.STARTED : Run.Event.SPLIT, run.update(path(name)));
			assertEquals(Run.Event.NONE, run.update(ChatEvents.parse("Challenge started: Path of " + name + ".")));
			ticks(run, TIMES.get(name).get(0));
			assertEquals(Run.Event.SPLIT, run.update(fight(BOSSES.get(name))));
			ticks(run, TIMES.get(name).get(1));
		}
		assertEquals(Run.Event.SPLIT, run.update(BEGIN));
		ticks(run, 5);
		assertEquals(Run.Event.SPLIT, run.update(fight("Tumeken's Warden")));
		ticks(run, 5);
		assertEquals(Run.Event.SPLIT, run.update(fight("Elidinis' Warden")));
		ticks(run, 5);
		assertEquals(Run.Event.FINISHED, run.update(COUNT));
		return run;
	}

	private static void save(Records records, CustomRun run)
	{
		for (int i = 0; i < run.getSplits().size(); i++)
		{
			records.addSegment(run.getSplits(), i, run.getSegmentKeys().get(i));
		}
		records.addRun(run.getSplits());
	}

	@Test
	public void keepsTheChosenNameOfASplitInAnyOrder()
	{
		// In the usual order, the fights are the splits after the puzzles.
		List<String> chosen = new ArrayList<>(Collections.nCopies(11, null));
		chosen.set(USUAL.indexOf("Scabaras") * 2 + 1, "Bug");
		chosen.set(10, "Last phase");
		List<String> names = SplitRows.build(play(OTHER), RAID, List.of(), Set.of(), TimeFormat.TICKS, SplitTimes.TOTAL, chosen)
			.stream().map(SplitRow::getName).collect(Collectors.toList());
		assertEquals(List.of("Scabaras puzzle", "Bug", "Apmeken puzzle", "Ba-Ba fight", "Crondis puzzle", "Zebak fight", "Het puzzle",
			"Akkha fight", "Wardens phase 1", "Wardens phase 2", "Last phase"), names);
	}

	@Test
	public void timesThePathsInAnyOrder()
	{
		CustomRun run = play(OTHER);
		assertEquals(1115, run.getTicks());
		List<SplitRow> rows = SplitRows.build(run, RAID, List.of(), Set.of(), TimeFormat.TICKS, SplitTimes.TOTAL, List.of());
		assertEquals(List.of("Kephri fight started", "Quick-Enter Path of Apmeken", "Ba-Ba fight started", "Quick-Enter Path of Crondis",
			"Zebak fight started", "Quick-Enter Path of Het", "Akkha fight started", "Begin Osmumten", "Tumeken's Warden fight started",
			"Elidinis' Warden fight started", "Tombs of Amascut KC"), rows.stream().map(row -> row.getStep().getName()).collect(Collectors.toList()));
		assertEquals(List.of("Scabaras puzzle", "Kephri fight", "Apmeken puzzle", "Ba-Ba fight", "Crondis puzzle", "Zebak fight", "Het puzzle",
			"Akkha fight", "Wardens phase 1", "Wardens phase 2", "Wardens phase 3"), rows.stream().map(SplitRow::getName).collect(Collectors.toList()));

		// The published version of the plugin only knows the steps of the route.
		assertEquals(RAID.getSteps().size(), run.getSplits().stream().map(Split::getStep).distinct().count());
		Records records = new Records();
		save(records, run);
		assertTrue(records.isValid(RAID));
		assertTrue(records.hasPersonalBest(RAID));
	}

	@Test
	public void comparesEachRoomWithItself()
	{
		CustomRun usual = play(USUAL);
		CustomRun other = play(OTHER);
		Rooms rooms = new Rooms(RAID);
		// The same times in each room, so nothing is gained or lost anywhere.
		assertEquals(other.getSplits(), rooms.arrange(usual.getSplits(), other.getOrder()));
		assertEquals(usual.getSplits(), rooms.arrange(other.getSplits(), usual.getOrder()));

		Records records = new Records();
		save(records, usual);
		for (int i = 0; i < 11; i++)
		{
			assertFalse(records.addSegment(other.getSplits(), i, other.getSegmentKeys().get(i)));
		}
		assertEquals(Integer.valueOf(1115), records.getSumOfBest(other.getSegmentKeys()));
		records.addRun(other.getSplits());
		assertEquals(other.getSplits(), records.getComparison(ComparisonSource.AVERAGE, 5, rooms));
		records.removeLastRun(rooms);
		assertEquals(Integer.valueOf(1115), records.getSumOfBest(usual.getSegmentKeys()));
	}

	@Test
	public void keepsTheRecordsOfTheUsualOrder()
	{
		CustomRun usual = play(USUAL);
		for (int i = 0; i < 11; i++)
		{
			assertEquals(Records.segmentKey(i, usual.getSplits().get(i).getStep()), usual.getSegmentKeys().get(i));
			assertFalse(usual.getSplits().get(i).isStart());
		}
		List<Split> splits = usual.getSplits();
		assertSame(splits, new Rooms(RAID).arrange(splits, usual.getOrder()));
	}

	@Test
	public void readsARunThatAnEarlierVersionSavedAgain()
	{
		CustomRun other = play(OTHER);
		List<Split> stripped = other.getSplits().stream().map(split -> new Split(split.getStep(), split.getTicks())).collect(Collectors.toList());
		Rooms rooms = new Rooms(RAID);
		assertEquals(other.getOrder(), rooms.getOrder(stripped));
		assertEquals(other.getOrder(), rooms.getOrder(other.getSplits()));
		Split start = other.getSplits().get(3);
		assertTrue(start.isStart());
		assertEquals(start, new Gson().fromJson(new Gson().toJson(start), Split.class));
	}

	@Test
	public void findsThePathAfterAnEntranceThatWentUnnoticed()
	{
		CustomRun run = new CustomRun(RAID);
		run.update(path("Het"));
		ticks(run, 10);
		run.update(fight("Akkha"));
		ticks(run, 10);
		assertEquals(Run.Event.SPLIT, run.update(fight("Ba-Ba")));
		assertTrue(run.getSplits().get(1).isMissed());
		assertEquals("Quick-Enter Path of Apmeken", RAID.getStep(run.getSplits().get(1)).getName());
		// The announcement alone is enough.
		assertEquals(Run.Event.SPLIT, run.update(ChatEvents.parse("Challenge started: Path of Crondis.")));
		assertEquals("Zebak fight started", run.getMissing().get(0).getName());
		assertEquals("Quick-Enter Path of Scabaras", run.getMissing().get(1).getName());
	}

	@Test
	public void leavesOutTimesThatAMissedSplitHides()
	{
		CustomRun other = play(OTHER);
		List<Split> splits = new ArrayList<>(other.getSplits());
		// The entrance of Crondis went unnoticed, so it is not known when Ba-Ba was over.
		splits.set(3, Split.start(splits.get(3).getStep(), splits.get(4).getTicks()).asMissed());
		CustomRun usual = play(USUAL);
		List<Split> arranged = new Rooms(RAID).arrange(splits, usual.getOrder());
		assertEquals(usual.getSplits().get(10), arranged.get(10));
		assertTrue(arranged.get(0).isMissed());
		assertTrue(arranged.get(6).isMissed());
		assertFalse(arranged.get(7).isMissed());
	}

	@Test
	public void startsOverInAnotherPath()
	{
		CustomRun run = new CustomRun(RAID);
		assertEquals(Run.Event.STARTED, run.update(path("Het")));
		ticks(run, 10);
		assertEquals(Run.Event.STARTED, run.update(path("Crondis")));
		assertEquals(0, run.getTicks());
		assertEquals("Zebak fight started", run.getMissing().get(0).getName());
	}

	@Test
	public void expectsTheOrderOfTheComparison()
	{
		CustomRun run = new CustomRun(RAID);
		run.expect(play(OTHER).getSplits());
		assertEquals("Kephri fight started", run.getMissing().get(0).getName());
		run.update(path("Het"));
		run.expect(play(OTHER).getSplits());
		assertEquals(List.of("Akkha fight started", "Quick-Enter Path of Scabaras"),
			run.getMissing().subList(0, 2).stream().map(Step::getName).collect(Collectors.toList()));
	}

	@Test
	public void leavesOtherSpeedrunsInTheirOrder()
	{
		GameEvent stone = GameEvent.interaction("Jump-to", "Stepping stone");
		GameEvent lap = new GameEvent(GameEvent.Category.LAP, "Ape Atoll Agility lap");
		for (Route route : List.of(Route.MOONS, Route.custom("a", "Lap", List.of(stone, stone, lap)),
			Route.custom("b", "One path", List.of(path("Het"), fight("Akkha"), COUNT)),
			Route.custom("c", "No end", List.of(path("Het"), fight("Akkha"), path("Crondis"), fight("Zebak")))))
		{
			assertFalse(new Rooms(route).isFlexible());
		}
		CustomRun run = new CustomRun(Route.custom("b", "One path", List.of(path("Het"), fight("Akkha"), COUNT)));
		assertEquals(Run.Event.NONE, run.update(path("Crondis")));

		Route other = Route.custom("d", "Expert", List.of(path("Scabaras"), path("Het"), COUNT));
		assertTrue(RAID.sharesStart(other));
		assertFalse(RAID.sharesStart(Route.MOONS));
		assertNull(new Rooms(RAID).getOrder(List.of()));
	}

	@Test
	public void hasNoStartsForMoons()
	{
		Rooms rooms = new Rooms(Route.MOONS);
		assertEquals(List.of(), rooms.getStarts());
		assertEquals(-1, rooms.findStart(path("Het")));
	}
}
