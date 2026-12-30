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
import net.runelite.api.Skill;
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

	@Test
	public void endsAnInteractionWhenItLeadsElsewhere()
	{
		GameEvent path = GameEvent.interaction("Quick-Enter", "Entry");
		GameEvent begin = GameEvent.interaction("Begin", "Osmumten");
		Interactions interactions = new Interactions();
		interactions.click("path", path, 10);
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 12));
		assertEquals(path, interactions.update(Interactions.NONE, 60, 60, null, 13));
		// The player runs on without a stop, and gets XP for something else.
		assertNull(interactions.update(Interactions.NONE, 2, 60, null, 14));
		interactions.click("begin", begin, 14);
		assertNull(interactions.update(Interactions.NONE, 2, 5, Skill.HITPOINTS, 15));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 16));
		// Gone as soon as the character answered, a short way but to another area.
		interactions.load();
		assertEquals(begin, interactions.update(Interactions.NONE, 6, 1, null, 17));
	}

	@Test
	public void countsAnInteractionWhenItGivesXp()
	{
		GameEvent talk = GameEvent.interaction("Talk-to", "Bobawu");
		GameEvent stone = GameEvent.interaction("Jump-to", "Stepping stone");
		GameEvent tree = GameEvent.interaction("Climb", "Tropical tree");
		Interactions interactions = new Interactions();

		// The first click is replaced before the player gets there.
		interactions.click("talk", talk, 10);
		assertNull(interactions.update(Interactions.NONE, 2, 6, null, 11));
		interactions.click("stone", stone, 11);
		assertNull(interactions.update(Interactions.NONE, 2, 4, null, 12));
		assertNull(interactions.update(Interactions.NONE, 1, 1, null, 13));
		assertNull(interactions.update(1, 0, 1, null, 14));

		// The next obstacle is clicked before the XP of this one.
		interactions.click("stone", stone, 15);
		interactions.click("tree", tree, 15);
		assertNull(interactions.update(1, 1, 1, null, 16));
		assertEquals(stone, interactions.update(Interactions.NONE, 1, 1, Skill.AGILITY, 17));
		assertNull(interactions.update(1, 0, 1, null, 18));
		assertEquals(tree, interactions.update(Interactions.NONE, 0, 1, Skill.AGILITY, 20));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 30));

		// The jump can begin a while after the player got there.
		interactions.click("stone", stone, 40);
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 42));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 43));
		assertNull(interactions.update(1, 1, 0, null, 44));
		assertEquals(stone, interactions.update(Interactions.NONE, 1, 0, Skill.AGILITY, 48));

		// The rope gives its XP before the swing, which goes straight on into the climb.
		interactions.click("rope", GameEvent.interaction("Swing", "Rope"), 60);
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 62));
		assertEquals("Swing Rope", interactions.update(Interactions.NONE, 0, 1, Skill.AGILITY, 63).getName());
		interactions.click("tree", tree, 63);
		assertNull(interactions.update(1, 5, 8, null, 64));
		assertNull(interactions.update(1, 1, 1, null, 65));
		assertEquals(tree, interactions.update(Interactions.NONE, 0, 1, Skill.AGILITY, 68));

		// This time the jump fails, and works after another click.
		interactions.click("stone", stone, 70);
		assertNull(interactions.update(1, 0, 1, null, 71));
		for (int tick = 72; tick < 85; tick++)
		{
			assertNull(interactions.update(Interactions.NONE, 0, 1, null, tick));
		}
		interactions.click("stone", stone, 86);
		assertNull(interactions.update(1, 0, 1, null, 87));
		assertEquals(stone, interactions.update(Interactions.NONE, 0, 1, Skill.AGILITY, 88));
	}

	@Test
	public void countsEveryItemUsedWithoutAStop()
	{
		GameEvent plant = GameEvent.interaction("Use", "Logavano seed -> Tithe patch");
		GameEvent water = GameEvent.interaction("Water", "Logavano seedling");
		Interactions interactions = new Interactions();
		int planted = 0;
		int tick = 0;
		// The animation of watering goes straight on into that of planting, so only the seed shows that it began.
		for (int patch = 0; patch < 25; patch++)
		{
			interactions.click("patch" + patch, plant, tick);
			interactions.spend();
			planted += plant.equals(interactions.update(1, 0, 1, null, ++tick)) ? 1 : 0;
			interactions.click("seedling" + patch, water, tick);
			planted += plant.equals(interactions.update(2, 1, 1, null, ++tick)) ? 1 : 0;
			planted += plant.equals(interactions.update(2, 0, 1, null, ++tick)) ? 1 : 0;
		}
		for (int i = 0; i < 5; i++)
		{
			planted += plant.equals(interactions.update(Interactions.NONE, 0, 1, null, ++tick)) ? 1 : 0;
		}
		assertEquals(25, planted);
	}

	@Test
	public void forgetsAClickToWalkUnlessTheUseBeganAlready()
	{
		GameEvent water = GameEvent.interaction("Water", "Logavano plant");
		Interactions interactions = new Interactions();
		interactions.click("one", water, 1);
		interactions.walk();
		assertNull(interactions.update(1, 0, 1, null, 2));
		assertNull(interactions.update(Interactions.NONE, 2, 3, null, 3));
		for (int tick = 4; tick < 6; tick++)
		{
			assertNull(interactions.update(Interactions.NONE, 0, 3, null, tick));
		}
		assertEquals(water, interactions.update(Interactions.NONE, 0, 3, null, 6));

		interactions.click("two", water, 20);
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 21));
		interactions.walk();
		for (int tick = 22; tick < 40; tick++)
		{
			// What the player does later has nothing to do with it.
			assertNull(interactions.update(tick == 25 ? 1 : Interactions.NONE, 0, 1, null, tick));
		}
	}

	@Test
	public void countsAnItemOnceWhenItLeavesAfterTheUseBegan()
	{
		GameEvent plant = GameEvent.interaction("Use", "Logavano seed -> Tithe patch");
		Interactions interactions = new Interactions();
		interactions.click("patch", plant, 1);
		assertNull(interactions.update(1, 0, 1, null, 2));
		interactions.spend();
		assertNull(interactions.update(1, 0, 1, null, 3));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 4));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 5));
		assertEquals(plant, interactions.update(Interactions.NONE, 0, 1, null, 6));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 7));
	}

	@Test
	public void followsARealLapOfApeAtoll()
	{
		// When each obstacle was clicked, when it began and when it gave XP, in ticks.
		String[] names = {"Stepping stone", "Tropical tree", "Monkeybars", "Skull slope", "Rope"};
		int[] clicks = {3, 14, 19, 27, 36};
		int[] begins = {8, 16, 22, 30, 43};
		int[] gains = {13, 19, 27, 34, 48};
		Interactions interactions = new Interactions();
		List<String> used = new ArrayList<>();
		for (int tick = 0; tick < 60; tick++)
		{
			boolean busy = false;
			boolean xp = false;
			for (int i = 0; i < names.length; i++)
			{
				busy |= tick >= begins[i] && tick < gains[i];
				xp |= tick == gains[i];
			}
			GameEvent event = interactions.update(busy ? 1 : Interactions.NONE, 1, 1, xp ? Skill.AGILITY : null, tick);
			if (event != null)
			{
				used.add(event.getName() + " " + tick);
			}
			for (int i = 0; i < names.length; i++)
			{
				if (tick == clicks[i])
				{
					interactions.click(names[i], GameEvent.interaction("", names[i]), tick);
				}
			}
		}
		assertEquals(List.of("Stepping stone 13", "Tropical tree 19", "Monkeybars 27", "Skull slope 34", "Rope 48"), used);
	}

	@Test
	public void keepsTheLastTreeWhenTheRopeGoesStraightIntoIt()
	{
		GameEvent rope = GameEvent.interaction("Swing", "Rope");
		GameEvent tree = GameEvent.interaction("Climb-down", "Tropical tree");
		GameEvent stone = GameEvent.interaction("Jump-to", "Stepping stone");
		Interactions interactions = new Interactions();
		interactions.click("rope", rope, 1);
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 3));
		assertEquals(rope, interactions.update(Interactions.NONE, 0, 1, Skill.AGILITY, 4));
		interactions.click("tree", tree, 4);
		assertNull(interactions.update(3488, 5, 8, null, 5));
		assertNull(interactions.update(3494, 1, 2, null, 6));
		assertNull(interactions.update(3494, 1, 4, null, 7));
		// Both clicks are for after the tree.
		interactions.walk();
		interactions.click("stone", stone, 8);
		assertNull(interactions.update(3494, 1, 9, null, 9));
		assertNull(interactions.update(3484, 1, 9, null, 10));
		assertEquals(tree, interactions.update(Interactions.NONE, 0, 9, Skill.AGILITY, 11));
	}

	@Test
	public void countsAnInteractionWithoutXpWhenItIsOver()
	{
		GameEvent door = GameEvent.interaction("Open", "Door");
		GameEvent ladder = GameEvent.interaction("Climb-up", "Ladder");
		Interactions interactions = new Interactions();
		interactions.click("door", door, 10);
		assertNull(interactions.update(Interactions.NONE, 2, 1, null, 11));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 12));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 13));
		// The player goes through.
		assertEquals(door, interactions.update(Interactions.NONE, 1, 1, null, 14));

		interactions.click("door", door, 40);
		interactions.cancel();
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 43));

		interactions.click("ladder", ladder, 50);
		assertNull(interactions.update(1, 0, 1, null, 51));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 52));
		assertNull(interactions.update(Interactions.NONE, 0, 1, null, 53));
		assertEquals(ladder, interactions.update(Interactions.NONE, 0, 1, null, 54));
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
