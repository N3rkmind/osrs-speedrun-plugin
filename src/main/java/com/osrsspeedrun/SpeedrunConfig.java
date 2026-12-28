package com.osrsspeedrun;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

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
}
