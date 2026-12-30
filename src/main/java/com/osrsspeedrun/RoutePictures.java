package com.osrsspeedrun;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;

/**
 * Finds the picture of a route: one of its own, or the game's icon for it, from the bosses and skills in the hiscores.
 */
@UtilityClass
class RoutePictures
{
	/** Drawn from the models of the game. */
	private static final Map<String, String> OWN = Map.of(
		Route.MOONS.getId(), "moons_of_peril.png",
		Route.TOMBS.getId(), "tombs_of_amascut.png",
		Route.TITHE_FARM.getId(), "tithe_farm.png",
		Route.HERBIBOAR.getId(), "herbiboar.png");

	/**
	 * @return the name of the picture that comes with the plugin for this route, or null if there is none
	 */
	@Nullable
	static String findOwn(Route route)
	{
		return RaidMode.ofCount(route) == RaidMode.EXPERT ? "tombs_of_amascut_expert.png" : OWN.get(route.getId());
	}

	/**
	 * @return what the route is about, or null if its events name nothing known
	 */
	@Nullable
	static HiscoreSkill find(Route route)
	{
		if (!route.isCustom())
		{
			return HiscoreSkill.LUNAR_CHESTS;
		}
		return Stream.concat(Stream.of(route.getStartEvent()), route.getSteps().stream().map(Step::getName))
			.map(RoutePictures::find)
			.filter(skill -> skill != null)
			.findFirst()
			.orElse(null);
	}

	@Nullable
	static HiscoreSkill find(String event)
	{
		String text = event.toLowerCase(Locale.ROOT);
		if (Stream.of("eclipse moon", "blue moon", "blood moon", "moons of peril").anyMatch(text::contains))
		{
			return HiscoreSkill.LUNAR_CHESTS;
		}
		if (text.contains("agility") || text.endsWith(" lap"))
		{
			return HiscoreSkill.AGILITY;
		}
		return Arrays.stream(HiscoreSkill.values())
			.filter(skill -> skill.getType() == HiscoreSkillType.BOSS && text.contains(skill.getName().toLowerCase(Locale.ROOT)))
			.findFirst()
			.orElse(null);
	}
}
