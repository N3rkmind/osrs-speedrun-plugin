package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import java.util.List;
import net.runelite.client.hiscore.HiscoreSkill;
import org.junit.Test;

public class RoutePicturesTest
{
	@Test
	public void showsWhatTheRouteIsAbout()
	{
		assertEquals(HiscoreSkill.LUNAR_CHESTS, RoutePictures.find(Route.MOONS));
		assertEquals(HiscoreSkill.HESPORI, RoutePictures.find(route(GameEvent.Category.KILL_COUNT, "Hespori")));
		assertEquals(HiscoreSkill.AGILITY, RoutePictures.find(route(GameEvent.Category.LAP, "Seers' Village lap")));
		assertNull(RoutePictures.find(route(GameEvent.Category.KILL_COUNT, "Something unknown")));
	}

	private static Route route(GameEvent.Category category, String name)
	{
		GameEvent event = new GameEvent(category, name);
		return Route.custom("test", "Test", List.of(event, event));
	}
}
