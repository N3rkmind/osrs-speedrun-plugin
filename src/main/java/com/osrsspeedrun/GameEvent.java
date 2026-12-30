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
		/** The player used something in the world. A click that leads to nothing is not one. */
		INTERACTION,
		/** Something begins, such as entering a boss room or the first hit on a boss. */
		START,
		/** A step inside an activity, such as one of the three Moons. It has no count of its own. */
		STEP,
		/** A finished activity that the game counts. */
		KILL_COUNT,
		LAP,
		COLLECTION_LOG
	}

	private static final String ATTACK = "Attack ";
	/** How the game writes what an item or a spell was used on. */
	private static final String ON = " -> ";
	/** Stands for any target in the key of a start. Saved with the speedruns, so it cannot change. */
	private static final String ANY = " *";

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
	 * @param key what {@link #getKey()} returned
	 * @return the event, or null if the key is unreadable
	 */
	@Nullable
	static GameEvent ofKey(String key)
	{
		for (Category category : Category.values())
		{
			if (key.startsWith(category + ":"))
			{
				return new GameEvent(category, key.substring(category.name().length() + 1));
			}
		}
		return null;
	}

	/**
	 * @param key the key of an event
	 * @return whether this is that event, the other way to enter the same room, or the game's announcement of the room that
	 * using it leads to
	 */
	boolean completes(String key)
	{
		if (withoutQuick(key).equals(withoutQuick(getKey())))
		{
			return true;
		}
		if (category != Category.START || !name.startsWith(ChatEvents.CHALLENGE_STARTED) || !key.startsWith(Category.INTERACTION + ":"))
		{
			return false;
		}
		String room = name.substring(ChatEvents.CHALLENGE_STARTED.length());
		return key.endsWith(" " + (room.equals("The Wardens") ? "Osmumten" : room));
	}

	/**
	 * @return the key that stands for doing the same as in this event to anything, or null if this is no use of something
	 */
	@Nullable
	String getAnyKey()
	{
		return category == Category.INTERACTION ? category + ":" + name.split(" ")[0] + ANY : null;
	}

	/**
	 * @param key the key of an event, or what {@link #getAnyKey()} returned
	 */
	boolean isStart(String key)
	{
		return key.endsWith(ANY) ? key.equals(getAnyKey()) : completes(key);
	}

	/**
	 * @return how to show the key of a start
	 */
	static String describeStart(String key)
	{
		GameEvent event = ofKey(key);
		return event == null ? key : key.endsWith(ANY) ? event.name.replace(ANY, " anything") : event.getShortName();
	}

	private static String withoutQuick(String key)
	{
		return key.replace(Category.INTERACTION + ":Quick-Enter ", Category.INTERACTION + ":Enter ");
	}

	/**
	 * @return whether the player attacked something, with a weapon or a spell
	 */
	boolean isAttack()
	{
		return category == Category.INTERACTION && name.startsWith(ATTACK) || isSpell();
	}

	boolean isSpell()
	{
		return category == Category.INTERACTION && name.startsWith("Cast ") && name.contains(ON);
	}

	/**
	 * @return the name to read at a glance, next to an icon that says what kind of event it is
	 */
	String getShortName()
	{
		if (category != Category.INTERACTION)
		{
			return name;
		}
		if (name.startsWith(ATTACK))
		{
			return name.substring(ATTACK.length());
		}
		return (isSpell() ? name.substring("Cast ".length()) : name).replace(ON, " on ");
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
