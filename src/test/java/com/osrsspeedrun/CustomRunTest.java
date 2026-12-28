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

	@Test
	public void startsOverWhenTheStartHappensAgainBeforeAnySplit()
	{
		CustomRun run = new CustomRun(Route.custom("id", "One lap", List.of(START, lap("Draynor", "5"))));
		run.update(START);
		ticks(run, 40);
		assertEquals(Run.Event.STARTED, run.update(START));
		ticks(run, 30);
		assertEquals(Run.Event.FINISHED, run.update(lap("Draynor", "6")));
		assertEquals(List.of(30), times(run));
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
		records.addRun(List.of(new Split(route.getSteps().get(0).getId(), 50), new Split(route.getSteps().get(1).getId(), 100)));
		assertTrue(records.hasPersonalBest(route));
		assertTrue(records.isValid(route));
		assertFalse(records.isValid(Route.MOONS));
	}
}
