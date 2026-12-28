package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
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
		assertEquals(new GameEvent(category, text), ChatEvents.parse(message));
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

	private static MoonsState kills(int eclipse, int blue, int blood)
	{
		Map<Moon, Integer> kills = new EnumMap<>(Moon.class);
		kills.put(Moon.ECLIPSE, eclipse);
		kills.put(Moon.BLUE, blue);
		kills.put(Moon.BLOOD, blood);
		return new MoonsState(false, false, EnumSet.noneOf(Moon.class), kills);
	}

	@Test
	public void noticesMoonKillsButNotTheValuesLoadedAtLogin()
	{
		MoonKills moonKills = new MoonKills();
		assertTrue(moonKills.update(kills(213, 213, 210)).isEmpty());
		assertEquals(List.of(Moon.BLOOD), moonKills.update(kills(213, 213, 211)));
		assertTrue(moonKills.update(kills(213, 213, 211)).isEmpty());
		moonKills.reset();
		assertTrue(moonKills.update(kills(214, 213, 211)).isEmpty());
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
