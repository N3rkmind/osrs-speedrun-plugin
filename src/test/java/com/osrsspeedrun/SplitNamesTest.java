package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import java.util.List;
import org.junit.Test;

public class SplitNamesTest
{
	private static final GameEvent COUNT = new GameEvent(GameEvent.Category.KILL_COUNT, "Tombs of Amascut KC");

	private static GameEvent fight(String name)
	{
		return new GameEvent(GameEvent.Category.START, name + " fight started");
	}

	private static List<String> names(GameEvent... events)
	{
		Route route = Route.custom("id", "Name", List.of(events));
		return SplitNames.of(route.getStartEvent(), route.getSteps());
	}

	@Test
	public void keepsTheEventWhenItDoesNotKnowWhatTheSplitIs()
	{
		GameEvent path = GameEvent.interaction("Quick-Enter", "Path of Het");
		// Not the boss of that path, and only one of the Wardens.
		assertEquals(List.of("Kephri start", "Tumeken's Warden start", "Tombs of Amascut KC"),
			names(path, fight("Kephri"), fight("Tumeken's Warden"), COUNT));
		assertEquals(List.of("Path of Het", "Tombs of Amascut KC"), names(GameEvent.interaction("Enter", "Tomb"), path, COUNT));
		assertEquals(List.of("Hespori KC"), names(fight("Hespori"), new GameEvent(GameEvent.Category.KILL_COUNT, "Hespori KC")));
	}

	@Test
	public void keepsTheNamesOfTheMoons()
	{
		assertEquals(List.of("Eclipse Moon", "Blue Moon", "Blood Moon", "Lunar Chest"), SplitNames.of(null, Route.MOONS.getSteps()));
	}
}
