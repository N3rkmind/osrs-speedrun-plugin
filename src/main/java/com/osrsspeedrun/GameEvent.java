package com.osrsspeedrun;

import javax.annotation.Nullable;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * Something the player just did.
 */
@Value
@AllArgsConstructor
class GameEvent
{
	enum Category
	{
		/** Something begins, such as entering a boss room or the first hit on a boss. */
		START,
		/** A step inside an activity, such as one of the three Moons. It has no count of its own. */
		STEP,
		/** A finished activity that the game counts. */
		KILL_COUNT,
		LAP,
		COLLECTION_LOG
	}

	Category category;
	String name;
	/** The new count as the game writes it, or null if there is none. */
	@Nullable
	String count;

	GameEvent(Category category, String name)
	{
		this(category, name, null);
	}

	/**
	 * Identifies the same event the next time it happens. Custom routes are saved with it, so changing it breaks them.
	 */
	String getKey()
	{
		return category + ":" + name;
	}

	String getText()
	{
		String text = category == Category.KILL_COUNT || category == Category.LAP ? "+1 " + name : name;
		return count == null ? text : text + " (" + count + ")";
	}
}
