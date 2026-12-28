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
		/** A click on something in the world. It counts at the click, whether or not it works. */
		INTERACTION,
		/** Something begins, such as entering a boss room or the first hit on a boss. */
		START,
		/** A step inside an activity, such as one of the three Moons. It has no count of its own. */
		STEP,
		/** An Agility obstacle passed. */
		OBSTACLE,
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

	/**
	 * @param option the menu option clicked, such as Open
	 * @param target what it was used on, as the game writes it without its colors
	 */
	static GameEvent interaction(String option, String target)
	{
		return new GameEvent(Category.INTERACTION, (option + " " + target.replaceFirst(" *\\(level-\\d+\\)$", "")).trim());
	}

	/**
	 * @return the name to choose it by. A lap is noticed when it ends, which its name alone does not say.
	 */
	String getLabel()
	{
		return category == Category.LAP ? name + " finished" : name;
	}

	String getText()
	{
		String text = category == Category.KILL_COUNT || category == Category.LAP ? "+1 " + name : name;
		return count == null ? text : text + " (" + count + ")";
	}
}
