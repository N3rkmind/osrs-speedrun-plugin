package com.osrsspeedrun;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(SpeedrunConfig.GROUP)
public interface SpeedrunConfig extends Config
{
	String GROUP = "osrs-speedrun-splits";

	@ConfigItem(
		keyName = "showOverlay",
		name = "Timer in the game",
		description = "Also show the timer over the game, during a run and near the boss rooms. The side panel always shows it."
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "announceFinish",
		name = "Final time in chat",
		description = "Show your final time in the chatbox when a run ends. Only you can see it."
	)
	default boolean announceFinish()
	{
		return true;
	}

	@ConfigSection(
		name = "Event messages",
		description = "Short messages that rise on the screen, like XP drops",
		position = 10
	)
	String EVENTS = "events";

	@ConfigItem(
		keyName = "showSteps",
		name = "Steps",
		description = "A step inside an activity, such as one Moon defeated.",
		position = 11,
		section = EVENTS
	)
	default boolean showSteps()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showKillCounts",
		name = "Kill counts",
		description = "A boss or activity whose count just went up. The Moons of Peril count when you open the Lunar Chest.",
		position = 12,
		section = EVENTS
	)
	default boolean showKillCounts()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showLaps",
		name = "Agility laps",
		description = "A finished agility lap.",
		position = 13,
		section = EVENTS
	)
	default boolean showLaps()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCollectionLog",
		name = "Collection log",
		description = "A new collection log item.",
		position = 14,
		section = EVENTS
	)
	default boolean showCollectionLog()
	{
		return true;
	}
}
