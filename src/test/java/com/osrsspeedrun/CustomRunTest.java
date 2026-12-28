package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class CustomRunTest
{
	private static final GameEvent START = new GameEvent(GameEvent.Category.START, "Agility started");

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
		assertEquals(Run.Event.NONE, run.update(lap("Draynor", "6"), 0));
		assertEquals(Run.Event.STARTED, run.update(START, 0));
		ticks(run, 50);
		assertEquals(Run.Event.NONE, run.update(lap("Varrock", "10"), 0));
		assertEquals(Run.Event.SPLIT, run.update(lap("Draynor", "7"), 0));
		ticks(run, 20);
		assertEquals(Run.Event.NONE, run.update(START, 0));
		ticks(run, 30);
		assertEquals(Run.Event.FINISHED, run.update(lap("Varrock", "11"), 0));
		ticks(run, 5);

		assertEquals(List.of(50, 100), times(run));
		assertEquals(100, run.getTicks());
		assertEquals(Run.Event.STARTED, run.update(START, 0));
		assertEquals(0, run.getTicks());
		assertTrue(run.getSplits().isEmpty());
	}

	@Test
	public void startsOverWhenTheStartHappensAgainBeforeAnySplit()
	{
		GameEvent kill = new GameEvent(GameEvent.Category.KILL_COUNT, "Hespori KC");
		CustomRun run = new CustomRun(Route.custom("id", "One kill", List.of(START, kill)));
		run.update(START, 0);
		ticks(run, 40);
		assertEquals(Run.Event.STARTED, run.update(START, 0));
		ticks(run, 30);
		assertEquals(Run.Event.FINISHED, run.update(kill, 0));
		assertEquals(List.of(30), times(run));
		assertFalse(run.startNextLap());
	}

	@Test
	public void timesLapsOneAfterTheOther()
	{
		GameEvent stone = new GameEvent(GameEvent.Category.OBSTACLE, "Stepping stone");
		GameEvent tree = new GameEvent(GameEvent.Category.OBSTACLE, "Tropical tree");
		CustomRun run = new CustomRun(Route.custom("id", "Ape Atoll", List.of(START, stone, tree, lap("Ape Atoll", "1"))));
		assertTrue(run.isLap());

		// The first obstacle was clicked 4 ticks before its XP.
		assertEquals(Run.Event.STARTED, run.update(START, 4));
		assertEquals(Run.Event.SPLIT, run.update(stone, 0));
		ticks(run, 20);
		assertEquals(Run.Event.SPLIT, run.update(tree, 0));
		ticks(run, 40);
		assertEquals(Run.Event.FINISHED, run.update(lap("Ape Atoll", "2"), 0));
		assertEquals(List.of(4, 24, 64), times(run));

		assertTrue(run.startNextLap());
		ticks(run, 10);
		assertEquals(Run.Event.SPLIT, run.update(stone, 0));
		// Without the tree this lap cannot be compared, but its end still starts the next one.
		ticks(run, 50);
		assertEquals(Run.Event.STARTED, run.update(lap("Ape Atoll", "3"), 0));
		assertEquals(0, run.getTicks());
		assertTrue(run.getSplits().isEmpty());
	}

	@Test
	public void ordersTheEventsOfOneTick()
	{
		GameEvent tree = new GameEvent(GameEvent.Category.OBSTACLE, "Tropical tree");
		assertEquals(List.of(START, tree), TickEvents.arrange(List.of(tree, START)));
		assertEquals(List.of(lap("Ape Atoll", "1")), TickEvents.arrange(List.of(lap("Ape Atoll", "1"), tree)));
	}

	@Test
	public void repeatsTheSameEvent()
	{
		GameEvent lap = lap("Draynor", "1");
		Route route = Route.custom("id", "Laps", List.of(lap, lap, lap));
		assertEquals("1. Draynor lap", route.getSteps().get(0).getName());
		assertEquals("2. Draynor lap", route.getSteps().get(1).getName());

		CustomRun run = new CustomRun(route);
		assertEquals(Run.Event.STARTED, run.update(lap, 0));
		ticks(run, 60);
		assertEquals(Run.Event.SPLIT, run.update(lap, 0));
		ticks(run, 60);
		assertEquals(Run.Event.FINISHED, run.update(lap, 0));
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
		records.addRun(List.of(new Split(route.getSteps().get(0).getId(), 50), new Split(route.getSteps().get(1).getId(), 100)));
		assertTrue(records.hasPersonalBest(route));
		assertTrue(records.isValid(route));
		assertFalse(records.isValid(Route.MOONS));
	}
}
