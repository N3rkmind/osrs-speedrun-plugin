package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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

	@Test
	public void hasAPictureForEachVerifiedRoute()
	{
		for (Route route : Route.VERIFIED)
		{
			assertNotNull(RoutePicturesTest.class.getResource(RoutePictures.findOwn(route)));
		}
		Route expert = route(GameEvent.Category.KILL_COUNT, "Tombs of Amascut: Expert Mode KC");
		assertEquals("tombs_of_amascut_expert.png", RoutePictures.findOwn(expert));
		assertNotNull(RoutePicturesTest.class.getResource(RoutePictures.findOwn(expert)));
		assertNull(RoutePictures.findOwn(route(GameEvent.Category.KILL_COUNT, "Hespori")));
	}

	private static Route route(GameEvent.Category category, String name)
	{
		GameEvent event = new GameEvent(category, name);
		return Route.custom("test", "Test", List.of(event, event));
	}
}
