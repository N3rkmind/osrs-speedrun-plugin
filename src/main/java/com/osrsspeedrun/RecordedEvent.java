package com.osrsspeedrun;

import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;
import net.runelite.api.Skill;

/**
 * One line of the list a speedrun is made from. Saved as JSON with the speedrun, so renaming a field loses it.
 */
@Value
@With
class RecordedEvent
{
	/** Tells the lines of one recording apart, also those of the same event. */
	int number;
	GameEvent event;
	/** When it first happened, in game ticks from any fixed moment, or null if that is not known. */
	@Nullable
	Integer tick;
	/** How many attacks in a row this line stands for. */
	int times;
	/** The skill it gave XP in, or null. */
	@Nullable
	Skill skill;
	/** The item that was picked up, or null. */
	@Nullable
	Integer item;
	/** Whether it is part of the speedrun, or null if the player did not choose yet. */
	@Nullable
	Boolean kept;
	/** What the player calls the split that this event ends, or null if they did not name it. */
	@Nullable
	String splitName;

	boolean isKept()
	{
		return Boolean.TRUE.equals(kept);
	}

	/**
	 * @return whether it can be used after it was read from the config
	 */
	boolean isValid()
	{
		return event != null && event.getCategory() != null && event.getName() != null;
	}
}
