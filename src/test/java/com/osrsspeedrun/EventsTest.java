package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class EventsTest
{
	private static void assertEvent(GameEvent.Category category, String text, String message)
	{
		GameEvent event = ChatEvents.parse(message);
		assertEquals(category, event.getCategory());
		assertEquals(text, event.getText());
	}

	@Test
	public void readsLapsFromChat()
	{
		assertEvent(GameEvent.Category.LAP, "+1 Prifddinas Agility Course lap (2)",
			"Your Prifddinas Agility Course lap count is: @mes_hl_red@2</col>.");
	}

	@Test
	public void readsKillCountsFromChat()
	{
		assertEvent(GameEvent.Category.KILL_COUNT, "+1 Moons of Peril KC (213)",
			"Your Lunar Chest count is: <col=ff0000>213</col>.");
		assertEvent(GameEvent.Category.KILL_COUNT, "+1 Nightmare KC (1,130)",
			"Your Nightmare kill count is: <col=ff0000>1,130</col>");
		assertEvent(GameEvent.Category.KILL_COUNT, "+1 Theatre of Blood: Entry Mode KC (73)",
			"Your completed Theatre of Blood: Entry Mode count is: <col=ff0000>73</col>.");
		assertEvent(GameEvent.Category.KILL_COUNT, "+1 Gauntlet KC (123)",
			"Your Gauntlet completion count is: <col=ff0000>123</col>.");
		assertEvent(GameEvent.Category.KILL_COUNT, "+1 TzHaar-Ket-Rak's First Challenge KC (1)",
			"Your completion count for TzHaar-Ket-Rak's First Challenge is: <col=ff0000>1</col>.");
	}

	@Test
	public void readsCollectionLogItems()
	{
		assertEvent(GameEvent.Category.COLLECTION_LOG, "Collection log: Eclipse Moon helm",
			"New item added to your collection log: <col=ff0000>Eclipse Moon helm</col>");
	}

	@Test
	public void ignoresOtherMessages()
	{
		assertNull(ChatEvents.parse("Your reward is: <col=ff0000>1</col> x <col=ff0000>Kebab</col>."));
		assertNull(ChatEvents.parse("Oh dear, you are dead!"));
	}

	private static MoonsState state(Moon room, boolean inCombat, int blueKills)
	{
		Map<Moon, Integer> kills = new EnumMap<>(Moon.class);
		kills.put(Moon.ECLIPSE, 213);
		kills.put(Moon.BLUE, blueKills);
		kills.put(Moon.BLOOD, 210);
		return new MoonsState(room, inCombat, EnumSet.noneOf(Moon.class), kills);
	}

	@Test
	public void followsAMoonFightButIgnoresTheValuesLoadedAtLogin()
	{
		MoonEvents events = new MoonEvents();
		assertTrue(events.update(state(null, false, 213)).isEmpty());
		assertEquals(List.of(new GameEvent(GameEvent.Category.START, "Blue Moon room entered")),
			events.update(state(Moon.BLUE, false, 213)));
		assertTrue(events.update(state(Moon.BLUE, false, 213)).isEmpty());
		assertEquals(List.of(new GameEvent(GameEvent.Category.START, "Blue Moon fight started")),
			events.update(state(null, true, 213)));
		assertEquals(List.of(new GameEvent(GameEvent.Category.STEP, "Blue Moon defeated")),
			events.update(state(null, true, 214)));
		assertTrue(events.update(state(null, false, 214)).isEmpty());

		events.reset();
		assertTrue(events.update(state(Moon.BLUE, true, 215)).isEmpty());
	}

	@Test
	public void startsABossFightOnce()
	{
		BossFights fights = new BossFights();
		assertTrue(fights.hit("Hespori", 10));
		assertFalse(fights.hit("Hespori", 14));
		fights.died("Flower");
		assertFalse(fights.hit("Hespori", 18));
		fights.died("Hespori");
		assertTrue(fights.hit("Hespori", 60));
		assertTrue(fights.hit("Hespori", 500));
	}

	private static GameEvent obstacle(String name)
	{
		return new GameEvent(GameEvent.Category.OBSTACLE, name);
	}

	@Test
	public void followsAgilityObstaclesButIgnoresTheXpLoadedAtLogin()
	{
		AgilityTraining training = new AgilityTraining();
		assertTrue(training.update(5000, 10).isEmpty());
		training.clickObject("Stepping stone", 15);
		training.clickObject("Stepping stone", 16);
		assertEquals(List.of(AgilityTraining.STARTED, obstacle("Stepping stone")), training.update(5010, 20));
		assertEquals(15, training.getStartTick());
		assertTrue(training.update(5010, 21).isEmpty());
		training.clickObject("Tropical tree", 25);
		assertEquals(List.of(obstacle("Tropical tree")), training.update(5020, 30));
		assertTrue(training.isTraining(130));
		assertFalse(training.isTraining(131));
		assertEquals(List.of(AgilityTraining.STARTED, obstacle("Obstacle")), training.update(5030, 200));
		assertEquals(200, training.getStartTick());

		training.reset();
		assertTrue(training.update(6000, 210).isEmpty());
		training.resume(6000, 220);
		assertEquals(List.of(obstacle("Obstacle")), training.update(6010, 230));
	}

	@Test
	public void spacesOutMessagesThatArriveTogether()
	{
		EventDrops drops = new EventDrops();
		drops.add(new GameEvent(GameEvent.Category.STEP, "first"), 0);
		drops.add(new GameEvent(GameEvent.Category.STEP, "second"), 0);

		assertEquals(List.of("first"), visible(drops, 0));
		assertEquals(List.of("first", "second"), visible(drops, EventDrops.GAP_NANOS));
		assertEquals(List.of("second"), visible(drops, EventDrops.DURATION_NANOS));
		assertTrue(visible(drops, EventDrops.DURATION_NANOS + EventDrops.GAP_NANOS).isEmpty());
		assertTrue(drops.isEmpty());
	}

	private static List<String> visible(EventDrops drops, long now)
	{
		List<String> texts = new ArrayList<>();
		drops.forEachVisible(now, (event, progress) -> texts.add(event.getText()));
		return texts;
	}
}
