package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class KnownEventsTest
{
	@Test
	public void remembersWhatWasUsedLately()
	{
		KnownEvents events = new KnownEvents();
		GameEvent rock = GameEvent.interaction("Inspect", "Rock");
		GameEvent driftwood = GameEvent.interaction("Inspect", "Driftwood");
		events.use(rock);
		events.use(driftwood);
		events.use(rock);
		assertEquals(List.of(rock, driftwood), events.getUsed());
	}

	private final KnownEvents known = new KnownEvents();

	@Test
	public void remembersEachEventOnceWithoutItsCount()
	{
		assertTrue(known.add(new GameEvent(GameEvent.Category.KILL_COUNT, "Hespori KC", "12")));
		assertFalse(known.add(new GameEvent(GameEvent.Category.KILL_COUNT, "Hespori KC", "13")));
		assertEquals(List.of(new GameEvent(GameEvent.Category.KILL_COUNT, "Hespori KC")), known.getSeen());
	}

	@Test
	public void leavesOutMoonsAndCollectionLog()
	{
		assertFalse(known.add(ChatEvents.parse("Your Lunar Chest count is: 5")));
		assertFalse(known.add(MoonEvents.roomEntered(Moon.BLUE)));
		assertFalse(known.add(new GameEvent(GameEvent.Category.COLLECTION_LOG, "Collection log: Something")));
	}

	@Test
	public void ignoresUnreadableSavedEvents()
	{
		known.load(Arrays.asList(null, new GameEvent(null, "x"), new GameEvent(GameEvent.Category.LAP, "Course lap")));
		assertEquals(1, known.getSeen().size());
	}

	@Test
	public void forgetsTheOldestWhenFull()
	{
		for (int i = 0; i < 61; i++)
		{
			known.add(new GameEvent(GameEvent.Category.LAP, i + " lap"));
		}
		assertEquals(60, known.getSeen().size());
		assertEquals("1 lap", known.getSeen().get(0).getName());
	}
}
