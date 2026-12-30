package com.osrsspeedrun;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(SpeedrunConfig.GROUP)
public interface SpeedrunConfig extends Config
{
	String GROUP = "osrs-speedrun-splits";

	@ConfigItem(
		keyName = "comparison",
		name = "Compare with",
		description = "What your splits and the graph are compared with. The average uses as many of your last runs as set below. A change applies from the next run."
	)
	default ComparisonSource comparison()
	{
		return ComparisonSource.PERSONAL_BEST;
	}

	@ConfigItem(
		keyName = "timeFormat",
		name = "Time format",
		description = "Show and compare in minutes and seconds, or in game ticks (0.6 seconds each). Records are the same either way."
	)
	default TimeFormat timeFormat()
	{
		return TimeFormat.TIME;
	}

	@ConfigItem(
		keyName = "splitTimes",
		name = "Split times",
		description = "Show the time since the start at each split, or how long each split took on its own. The gaps follow this choice."
	)
	default SplitTimes splitTimes()
	{
		return SplitTimes.TOTAL;
	}

	@ConfigItem(
		keyName = "ownLooks",
		name = "Looks of speedruns",
		description = "Show each speedrun in the look chosen for it. Turn this off to see all of them in the look of your settings."
	)
	default boolean ownLooks()
	{
		return true;
	}

	@Range(min = 2, max = Records.MAX_HISTORY)
	@ConfigItem(
		keyName = "historySize",
		name = "Runs in history",
		description = "How many of your last finished runs to keep, and to use for the average. Older ones are erased after your next run, but never your personal best. Each speedrun can have its own number instead."
	)
	default int historySize()
	{
		return 5;
	}

	@ConfigItem(
		keyName = "finishCountdown",
		name = "Time left bar",
		description = "Under the result of a run, show a bar that empties until the result disappears."
	)
	default boolean finishCountdown()
	{
		return true;
	}

	@ConfigItem(
		keyName = "openCurrentSplit",
		name = "Open the current split",
		description = "During a run, the side panel shows the average, personal best and last runs of the split you are on."
	)
	default boolean openCurrentSplit()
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

	@ConfigItem(
		keyName = "finishEffect",
		name = "When a run ends",
		description = "The animation over the game at the end of a run slower than your average. A change shows an example."
	)
	default FinishEffect finishEffect()
	{
		return FinishEffect.LIGHT;
	}

	@ConfigItem(
		keyName = "betterEffect",
		name = "Better than average",
		description = "The animation over the game when a run is as fast as the average of your last runs, or faster. A change shows an example."
	)
	default FinishEffect betterEffect()
	{
		return FinishEffect.LIGHT;
	}

	@ConfigItem(
		keyName = "bestEffect",
		name = "On a personal best",
		description = "The animation over the game when you beat your personal best. A change shows an example."
	)
	default FinishEffect bestEffect()
	{
		return FinishEffect.SPEED_LINES;
	}

	@Range(min = 1, max = 300)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "finishSeconds",
		name = "Keep result for",
		description = "How long the timer stays over the game after a run ends."
	)
	default int finishSeconds()
	{
		return 20;
	}

	@ConfigSection(
		name = "What the timer shows",
		description = "Fine tuning of the look chosen in the side panel, for the timer over the game. A speedrun with a look of its own keeps that.",
		position = 5,
		closedByDefault = true
	)
	String OVERLAY = "overlay";

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show timer in the game",
		description = "Show the timer over the game, during a run, for a while after it and near the Moons boss rooms.",
		position = -1
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showTitle",
		name = "Title",
		description = "The name of the speedrun.",
		position = 6,
		section = OVERLAY
	)
	default boolean showTitle()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showSplits",
		name = "Splits",
		description = "The list of splits with their times.",
		position = 7,
		section = OVERLAY
	)
	default boolean showSplits()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showTimer",
		name = "Time",
		description = "The time of the current run.",
		position = 8,
		section = OVERLAY
	)
	default boolean showTimer()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showPersonalBest",
		name = "Personal best",
		description = "The time of your best run.",
		position = 9,
		section = OVERLAY
	)
	default boolean showPersonalBest()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCurrentSplit",
		name = "Current split",
		description = "How long the current split has taken on its own, next to its time in the run you compare with.",
		position = 10,
		section = OVERLAY
	)
	default boolean showCurrentSplit()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showGraph",
		name = "Graph",
		description = "Your run against the one you compare with. Choose which graphs below.",
		position = 11,
		section = OVERLAY
	)
	default boolean showGraph()
	{
		return true;
	}

	@ConfigItem(
		keyName = "graphs",
		name = "Graphs",
		description = "Ahead or behind: your gap to the run you compare with. Ghost curve: how long each split took, over the curve of that run.",
		position = 12,
		section = OVERLAY
	)
	default GraphType graphs()
	{
		return GraphType.GAP;
	}

	@ConfigItem(
		keyName = "showPreviousSegment",
		name = "Previous segment",
		description = "The time gained or lost in the last finished split.",
		position = 13,
		section = OVERLAY
	)
	default boolean showPreviousSegment()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showBestPossibleTime",
		name = "Best possible time",
		description = "The time you get if every split left is your fastest.",
		position = 14,
		section = OVERLAY
	)
	default boolean showBestPossibleTime()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showSumOfBest",
		name = "Sum of best",
		description = "The time of a run made of your fastest splits.",
		position = 15,
		section = OVERLAY
	)
	default boolean showSumOfBest()
	{
		return false;
	}

	@ConfigSection(
		name = "Event messages",
		description = "Short messages that rise on the screen, like XP drops",
		position = 20,
		closedByDefault = true
	)
	String EVENTS = "events";

	@ConfigItem(
		keyName = "showEvents",
		name = "Show event messages",
		description = "Turns all of these messages on or off. Events are still followed when it is off, so your splits keep working.",
		position = 10,
		section = EVENTS
	)
	default boolean showEvents()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showStarts",
		name = "Starts",
		description = "Something begins, such as entering a Moon's room or your first hit on a boss.",
		position = 11,
		section = EVENTS
	)
	default boolean showStarts()
	{
		return true;
	}

	@ConfigItem(
		keyName = "startColor",
		name = "Starts color",
		description = "The color of these messages. Changing it shows an example.",
		position = 12,
		section = EVENTS
	)
	default Color startColor()
	{
		return new Color(0xFF9F45);
	}

	@ConfigItem(
		keyName = "showSteps",
		name = "Steps",
		description = "A step inside an activity, such as one Moon defeated.",
		position = 13,
		section = EVENTS
	)
	default boolean showSteps()
	{
		return true;
	}

	@ConfigItem(
		keyName = "stepColor",
		name = "Steps color",
		description = "The color of these messages. Changing it shows an example.",
		position = 14,
		section = EVENTS
	)
	default Color stepColor()
	{
		return new Color(0x7FD4FF);
	}

	@ConfigItem(
		keyName = "showKillCounts",
		name = "Kill counts",
		description = "A boss or activity whose count just went up. The Moons of Peril count when you open the Lunar Chest.",
		position = 15,
		section = EVENTS
	)
	default boolean showKillCounts()
	{
		return true;
	}

	@ConfigItem(
		keyName = "killCountColor",
		name = "Kill counts color",
		description = "The color of these messages. Changing it shows an example.",
		position = 16,
		section = EVENTS
	)
	default Color killCountColor()
	{
		return new Color(0xFFD23F);
	}

	@ConfigItem(
		keyName = "showLaps",
		name = "Agility laps",
		description = "A finished agility lap.",
		position = 17,
		section = EVENTS
	)
	default boolean showLaps()
	{
		return true;
	}

	@ConfigItem(
		keyName = "lapColor",
		name = "Agility laps color",
		description = "The color of these messages. Changing it shows an example.",
		position = 18,
		section = EVENTS
	)
	default Color lapColor()
	{
		return new Color(0x3DDC6B);
	}

	@ConfigItem(
		keyName = "showCollectionLog",
		name = "Collection log",
		description = "A new collection log item.",
		position = 19,
		section = EVENTS
	)
	default boolean showCollectionLog()
	{
		return true;
	}

	@ConfigItem(
		keyName = "collectionLogColor",
		name = "Collection log color",
		description = "The color of these messages. Changing it shows an example.",
		position = 20,
		section = EVENTS
	)
	default Color collectionLogColor()
	{
		return new Color(0xE29BFF);
	}
}
