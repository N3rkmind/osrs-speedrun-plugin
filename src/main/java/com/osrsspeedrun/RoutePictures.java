package com.osrsspeedrun;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;

/**
 * Finds the game's own icon for a route, from the bosses and skills in the hiscores.
 */
@UtilityClass
class RoutePictures
{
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
		return Stream.concat(Stream.of(route.getStartName()), route.getSteps().stream().map(Step::getName))
			.map(RoutePictures::find)
			.filter(skill -> skill != null)
			.findFirst()
			.orElse(null);
	}

	@Nullable
	private static HiscoreSkill find(String event)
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
