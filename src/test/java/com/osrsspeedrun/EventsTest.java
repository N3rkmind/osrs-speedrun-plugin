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
	@Test
	public void readsCountsFromChat()
	{
		assertEquals("+1 Prifddinas Agility Course lap (2)",
			ChatEvents.parse("Your Prifddinas Agility Course lap count is: @mes_hl_red@2</col>."));
		assertEquals("+1 Nightmare kill (1,130)", ChatEvents.parse("Your Nightmare kill count is: <col=ff0000>1,130</col>"));
		assertEquals("+1 Theatre of Blood: Entry Mode (73)",
			ChatEvents.parse("Your completed Theatre of Blood: Entry Mode count is: <col=ff0000>73</col>."));
		assertEquals("+1 Wintertodt (4)", ChatEvents.parse("Your subdued Wintertodt count is: <col=ff0000>4</col>."));
		assertEquals("+1 TzHaar-Ket-Rak's First Challenge (1)",
			ChatEvents.parse("Your completion count for TzHaar-Ket-Rak's First Challenge is: <col=ff0000>1</col>."));
	}

	@Test
	public void readsCollectionLogItems()
	{
		assertEquals("Collection log: Eclipse Moon helm",
			ChatEvents.parse("New item added to your collection log: <col=ff0000>Eclipse Moon helm</col>"));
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
		drops.add("first", 0);
		drops.add("second", 0);

		assertEquals(List.of("first"), visible(drops, 0));
		assertEquals(List.of("first", "second"), visible(drops, EventDrops.GAP_NANOS));
		assertEquals(List.of("second"), visible(drops, EventDrops.DURATION_NANOS));
		assertTrue(visible(drops, EventDrops.DURATION_NANOS + EventDrops.GAP_NANOS).isEmpty());
		assertTrue(drops.isEmpty());
	}

	private static List<String> visible(EventDrops drops, long now)
	{
		List<String> texts = new ArrayList<>();
		drops.forEachVisible(now, (text, progress) -> texts.add(text));
		return texts;
	}
}
