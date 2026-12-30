package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class CustomRunTest
{
	private static final GameEvent START = new GameEvent(GameEvent.Category.START, "Hespori fight started");

	private static GameEvent lap(String course, String count)
	{
		return new GameEvent(GameEvent.Category.LAP, course + " lap", count);
	}

	private static void ticks(CustomRun run, int count)
	{
		for (int i = 0; i < count; i++)
		{
			run.tick();
		}
	}

	private static List<Integer> times(Run run)
	{
		return run.getSplits().stream().map(Split::getTicks).collect(Collectors.toList());
	}

	@Test
	public void timesStepsInOrderWhateverTheirCount()
	{
		Route route = Route.custom("id", "Two courses", List.of(START, lap("Draynor", "5"), lap("Varrock", "9")));
		CustomRun run = new CustomRun(route);
		ticks(run, 10);
		assertEquals(Run.Event.NONE, run.update(lap("Draynor", "6")));
		assertEquals(Run.Event.STARTED, run.update(START));
		ticks(run, 50);
		assertEquals(Run.Event.NONE, run.update(lap("Varrock", "10")));
		assertEquals(Run.Event.SPLIT, run.update(lap("Draynor", "7")));
		ticks(run, 20);
		assertEquals(Run.Event.NONE, run.update(START));
		ticks(run, 30);
		assertEquals(Run.Event.FINISHED, run.update(lap("Varrock", "11")));
		ticks(run, 5);

		assertEquals(List.of(50, 100), times(run));
		assertEquals(100, run.getTicks());
		assertEquals(Run.Event.STARTED, run.update(START));
		assertEquals(0, run.getTicks());
		assertTrue(run.getSplits().isEmpty());
	}

	private static final GameEvent ROCK = GameEvent.interaction("Inspect", "Rock");
	private static final GameEvent SEAWEED = GameEvent.interaction("Inspect", "Seaweed");
	private static final GameEvent HARVESTED = new GameEvent(GameEvent.Category.KILL_COUNT, "herbiboar harvest KC");

	@Test
	public void startsWithAnyOfItsStartsAsSoonAsThatBegins()
	{
		Route route = Route.custom("id", "Herbiboar", List.of(ROCK, HARVESTED)).withOtherStarts(List.of(ROCK.getAnyKey()));
		Gson gson = new Gson();
		assertEquals(route, gson.fromJson(gson.toJson(route), Route.class));
		CustomRun run = new CustomRun(route);
		GameEvent driftwood = GameEvent.interaction("Inspect", "Driftwood");
		assertEquals(Run.Event.NONE, run.begin(GameEvent.interaction("Attack", "Tunnel")));
		assertEquals(Run.Event.STARTED, run.begin(driftwood));
		ticks(run, 12);
		assertEquals(Run.Event.NONE, run.update(driftwood));
		assertEquals(Run.Event.NONE, run.begin(SEAWEED));
		ticks(run, 3);
		assertEquals(Run.Event.NONE, run.update(SEAWEED));
		assertEquals(Run.Event.NONE, run.update(ROCK));
		ticks(run, 60);
		assertEquals(Run.Event.FINISHED, run.update(HARVESTED));
		assertEquals(List.of(75), times(run));
		assertEquals(Run.Event.STARTED, run.begin(ROCK));
	}

	@Test
	public void canHaveItsOtherStartsAsSplitsToo()
	{
		Route route = Route.custom("id", "Herbiboar", List.of(ROCK, SEAWEED, HARVESTED)).withOtherStarts(List.of(SEAWEED.getKey()));
		CustomRun run = new CustomRun(route);
		assertEquals(Run.Event.STARTED, run.begin(SEAWEED));
		ticks(run, 5);
		assertEquals(Run.Event.NONE, run.update(SEAWEED));
		ticks(run, 5);
		assertEquals(Run.Event.SPLIT, run.update(SEAWEED));
		assertEquals(Run.Event.FINISHED, run.update(HARVESTED));
	}

	@Test
	public void onlyStartsEarlyWithSeveralStarts()
	{
		CustomRun run = new CustomRun(Route.custom("id", "Herbiboar", List.of(ROCK, HARVESTED)));
		assertEquals(Run.Event.NONE, run.begin(ROCK));
		assertEquals(Run.Event.STARTED, run.update(ROCK));
	}

	@Test
	public void startsOverWhenTheStartHappensAgainBeforeAnySplit()
	{
		GameEvent kill = new GameEvent(GameEvent.Category.KILL_COUNT, "Hespori KC");
		CustomRun run = new CustomRun(Route.custom("id", "One kill", List.of(START, kill)));
		run.update(START);
		ticks(run, 40);
		assertEquals(Run.Event.STARTED, run.update(START));
		ticks(run, 30);
		assertEquals(Run.Event.FINISHED, run.update(kill));
		assertEquals(List.of(30), times(run));
		assertFalse(run.startNextLap());
	}

	private static GameEvent warden(String name)
	{
		return new GameEvent(GameEvent.Category.START, name + " Warden fight started");
	}

	@Test
	public void takesTheWardensInEitherOrder()
	{
		GameEvent door = GameEvent.interaction("Enter", "Tomb");
		GameEvent count = new GameEvent(GameEvent.Category.KILL_COUNT, "Tombs of Amascut KC");
		Route route = Route.custom("id", "Toa", List.of(door, warden("Elidinis'"), warden("Tumeken's"), count));
		for (List<String> order : List.of(List.of("Elidinis'", "Tumeken's"), List.of("Tumeken's", "Elidinis'")))
		{
			CustomRun run = new CustomRun(route);
			run.update(door);
			ticks(run, 10);
			assertEquals(Run.Event.SPLIT, run.update(warden(order.get(0))));
			ticks(run, 10);
			assertEquals(Run.Event.NONE, run.update(warden(order.get(0))));
			assertEquals(Run.Event.SPLIT, run.update(warden(order.get(1))));
			ticks(run, 10);
			assertEquals(Run.Event.FINISHED, run.update(count));
			assertEquals(List.of(10, 20, 30), times(run));

			Records records = new Records();
			records.addRun(run.getSplits(), Records.MAX_HISTORY);
			assertTrue(records.isValid(route));
			assertTrue(records.hasPersonalBest(route));
			assertEquals(3, SplitRows.build(run, route, records.getPersonalBest(), Set.of(), TimeFormat.TIME, SplitTimes.TOTAL, List.of()).size());
		}
	}

	@Test
	public void timesFromTheEntranceOfARoom()
	{
		GameEvent path = GameEvent.interaction("Quick-Enter", "Path of Crondis");
		GameEvent begin = GameEvent.interaction("Begin", "Osmumten");
		GameEvent count = new GameEvent(GameEvent.Category.KILL_COUNT, "Tombs of Amascut KC");
		GameEvent announced = ChatEvents.parse("Challenge started: Path of Crondis.");
		CustomRun run = new CustomRun(Route.custom("id", "Toa", List.of(path, begin, count)));
		assertEquals(Run.Event.STARTED, run.update(path));
		ticks(run, 8);
		assertEquals(Run.Event.NONE, run.update(announced));
		assertEquals(Run.Event.NONE, run.update(ChatEvents.parse("Challenge started: Zebak.")));
		ticks(run, 2);
		assertEquals(Run.Event.SPLIT, run.update(ChatEvents.parse("Challenge started: The Wardens.")));
		assertEquals(Run.Event.NONE, run.update(begin));
		ticks(run, 5);
		assertEquals(Run.Event.FINISHED, run.update(count));
		assertEquals(List.of(10, 15), times(run));
		assertFalse(run.getSplits().get(0).isMissed());

		assertEquals(Run.Event.STARTED, run.update(path));
		assertEquals(Run.Event.NONE, run.update(announced));
		// Entering again is a new attempt, also if only the announcement is noticed.
		ticks(run, 20);
		assertEquals(Run.Event.STARTED, run.update(announced));
		assertEquals(Run.Event.NONE, run.update(path));
		ticks(run, 20);
		assertEquals(Run.Event.STARTED, run.update(announced));
		run.reset();
		run.update(path);
		run.update(announced);
		assertEquals(Run.Event.STARTED, run.update(path));
	}

	@Test
	public void goesOnAfterAUseThatWentUnnoticed()
	{
		GameEvent door = GameEvent.interaction("Enter", "Tomb");
		GameEvent begin = GameEvent.interaction("Begin", "Osmumten");
		GameEvent count = new GameEvent(GameEvent.Category.KILL_COUNT, "Tombs of Amascut KC");
		Route route = Route.custom("id", "Toa", List.of(door, START, begin, warden("Elidinis'"), warden("Tumeken's"), count));
		CustomRun run = new CustomRun(route);
		run.update(door);
		ticks(run, 10);
		// A boss is not skipped for what comes after it.
		assertEquals(Run.Event.NONE, run.update(warden("Tumeken's")));
		run.update(START);
		ticks(run, 20);
		assertEquals(Run.Event.SPLIT, run.update(warden("Tumeken's")));
		ticks(run, 10);
		assertEquals(Run.Event.NONE, run.update(begin));
		run.update(warden("Elidinis'"));
		ticks(run, 10);
		assertEquals(Run.Event.FINISHED, run.update(count));
		assertEquals(List.of(10, 30, 30, 40, 50), times(run));
		assertTrue(run.getSplits().get(1).isMissed());

		Records records = new Records();
		for (int i = 0; i < 5; i++)
		{
			// Only those after a known split have a time of their own.
			assertEquals(i == 0 || i > 2, records.addSegment(run.getSplits(), i, run.getSegmentKeys().get(i)));
		}
		assertTrue(records.addRun(run.getSplits(), Records.MAX_HISTORY));
		Records loaded = new Gson().fromJson(new Gson().toJson(records), Records.class);
		assertTrue(loaded.isValid(route));
		assertTrue(loaded.hasPersonalBest(route));
		assertEquals(records.getPersonalBest(), loaded.getPersonalBest());
		assertTrue(loaded.getComparison(ComparisonSource.AVERAGE, 5, run.getRooms()).get(1).isMissed());
		for (SplitTimes times : SplitTimes.values())
		{
			List<SplitRow> rows = SplitRows.build(run, route, loaded.getPersonalBest(), Set.of(), TimeFormat.TICKS, times, List.of());
			assertEquals("-", rows.get(1).getTime());
			assertEquals("", rows.get(1).getDelta());
			assertEquals(times == SplitTimes.TOTAL ? "30" : "-", rows.get(2).getTime());
		}
		assertEquals(4, DeltaGraph.build(run, loaded.getPersonalBest(), Set.of()).getPoints().size());
		loaded.removeRun(any -> true, run.getRooms());
		assertFalse(loaded.hasPersonalBest(route));
	}

	@Test
	public void stopsWithoutATimeWhenAStepWasMissed()
	{
		GameEvent other = new GameEvent(GameEvent.Category.START, "Akkha fight started");
		GameEvent count = new GameEvent(GameEvent.Category.KILL_COUNT, "Hespori KC");
		CustomRun run = new CustomRun(Route.custom("id", "Two", List.of(START, other, count)));
		run.update(START);
		ticks(run, 10);
		assertEquals(Run.Event.INCOMPLETE, run.update(count));
		assertEquals(Run.Phase.FINISHED, run.getPhase());
		assertEquals("Akkha fight started", run.getMissing().get(0).getName());
		ticks(run, 10);
		assertEquals(10, run.getTicks());
		assertEquals(Run.Event.STARTED, run.update(START));

		// The same count is also a split on the way, so its turn may still come.
		run = new CustomRun(Route.custom("id", "Twice", List.of(START, other, count, count)));
		run.update(START);
		assertEquals(Run.Event.NONE, run.update(count));
	}

	@Test
	public void timesLapsOfACourse()
	{
		GameEvent stone = GameEvent.interaction("Jump-to", "Stepping stone");
		GameEvent tree = GameEvent.interaction("Climb", "Tropical tree");
		CustomRun run = new CustomRun(Route.custom("id", "Ape Atoll", List.of(stone, tree, lap("Ape Atoll", "1"))));
		assertTrue(run.isLap());

		assertEquals(Run.Event.NONE, run.update(tree));
		assertEquals(Run.Event.STARTED, run.update(stone));
		ticks(run, 20);
		assertEquals(Run.Event.SPLIT, run.update(tree));
		ticks(run, 40);
		assertEquals(Run.Event.FINISHED, run.update(lap("Ape Atoll", "2")));
		assertEquals(List.of(20, 60), times(run));

		assertFalse(run.startNextLap());
		assertEquals(Run.Event.STARTED, run.update(stone));
		ticks(run, 50);
		// Without the tree this lap cannot be compared.
		assertEquals(Run.Event.CANCELLED, run.update(lap("Ape Atoll", "3")));
		assertEquals(Run.Phase.WAITING, run.getPhase());

		// A lap left halfway does not keep the next one from starting.
		run.update(stone);
		ticks(run, 20);
		run.update(tree);
		assertEquals(Run.Event.STARTED, run.update(stone));
		assertEquals(0, run.getTicks());
		assertTrue(run.getSplits().isEmpty());
	}

	@Test
	public void startsALapAtTheEndOfTheLastOne()
	{
		CustomRun run = new CustomRun(Route.custom("id", "Laps", List.of(lap("Ape Atoll", "1"), lap("Ape Atoll", "2"))));
		assertEquals(Run.Event.STARTED, run.update(lap("Ape Atoll", "3")));
		ticks(run, 60);
		assertEquals(Run.Event.FINISHED, run.update(lap("Ape Atoll", "4")));
		assertTrue(run.startNextLap());
		assertEquals(Run.Phase.RUNNING, run.getPhase());
	}

	@Test
	public void ordersTheEventsOfOneTick()
	{
		GameEvent tree = GameEvent.interaction("Climb", "Tropical tree");
		assertEquals(List.of(tree, lap("Ape Atoll", "1")), TickEvents.arrange(List.of(lap("Ape Atoll", "1"), tree)));
	}

	@Test
	public void repeatsTheSameEvent()
	{
		GameEvent lap = lap("Draynor", "1");
		Route route = Route.custom("id", "Laps", List.of(lap, lap, lap));
		assertEquals("1. Draynor lap", route.getSteps().get(0).getName());
		assertEquals("2. Draynor lap", route.getSteps().get(1).getName());

		CustomRun run = new CustomRun(route);
		assertEquals(Run.Event.STARTED, run.update(lap));
		ticks(run, 60);
		assertEquals(Run.Event.SPLIT, run.update(lap));
		ticks(run, 60);
		assertEquals(Run.Event.FINISHED, run.update(lap));
		assertEquals(List.of(60, 120), times(run));
	}

	@Test
	public void survivesSavingAndLoading()
	{
		Gson gson = new Gson();
		Route route = Route.custom("id", "Two courses", List.of(START, lap("Draynor", "5"), lap("Varrock", "9")));
		Route loaded = gson.fromJson(gson.toJson(route), Route.class);
		assertEquals(route, loaded);
		assertTrue(loaded.isValid());
		assertFalse(gson.fromJson("{\"id\":\"x\"}", Route.class).isValid());

		Records records = new Records();
		records.addRun(List.of(new Split(route.getSteps().get(0).getId(), 50), new Split(route.getSteps().get(1).getId(), 100)), Records.MAX_HISTORY);
		assertTrue(records.hasPersonalBest(route));
		assertTrue(records.isValid(route));
		assertFalse(records.isValid(Route.MOONS));
	}
}
