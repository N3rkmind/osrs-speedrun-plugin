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
		records.addRun(List.of(new Split(route.getSteps().get(0).getId(), 50), new Split(route.getSteps().get(1).getId(), 100)));
		assertTrue(records.hasPersonalBest(route));
		assertTrue(records.isValid(route));
		assertFalse(records.isValid(Route.MOONS));
	}
}
