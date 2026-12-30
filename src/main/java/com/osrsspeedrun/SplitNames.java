package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;

/**
 * Names the splits of the Tombs of Amascut after what the player does during them. A split is saved as the event that ends
 * it, but "Kephri fight started" ends the puzzle before that boss. Any other split keeps the name of its event.
 */
@UtilityClass
class SplitNames
{
	/** The boss behind the puzzle of each path. */
	private static final Map<String, String> BOSSES = Map.of("Crondis", "Zebak", "Scabaras", "Kephri", "Het", "Akkha", "Apmeken", "Ba-Ba");
	private static final String USE = GameEvent.Category.INTERACTION + ":";
	private static final String START = GameEvent.Category.START + ":";
	private static final String FIGHT = " fight started";
	private static final String PATH = " Path of ";
	private static final String WARDEN = " Warden" + FIGHT;
	private static final String LAST_ROOM = " Osmumten";

	/**
	 * @param start the key of the event that started the run, or null in the built-in route
	 * @param steps the steps in the order of the run
	 * @return the name of each step
	 */
	static List<String> of(@Nullable String start, List<Step> steps)
	{
		List<String> names = new ArrayList<>();
		String before = start;
		int wardens = 0;
		for (Step step : steps)
		{
			String event = step.getEvent();
			names.add(before == null || event == null ? step.getName() : describe(before, step, wardens));
			if (isWarden(event))
			{
				wardens++;
			}
			before = event;
		}
		return names;
	}

	/**
	 * @param start the key of the event that started the run, or null in the built-in route
	 * @param steps the steps in the order of the run
	 * @return what ends each step
	 */
	static List<String> getEnds(@Nullable String start, List<Step> steps)
	{
		List<String> ends = new ArrayList<>();
		String before = start;
		for (Step step : steps)
		{
			ends.add(isBossFight(before, step.getEvent()) ? "Death of " + before.substring(START.length(), before.length() - FIGHT.length()) : step.getName());
			before = step.getEvent();
		}
		return ends;
	}

	/**
	 * @param wardens how many of the two Wardens were fought before this split ends
	 */
	private static String describe(String before, Step step, int wardens)
	{
		String event = step.getEvent();
		for (Map.Entry<String, String> room : BOSSES.entrySet())
		{
			String fight = START + room.getValue() + FIGHT;
			if (event.equals(fight) && isUse(before, PATH + room.getKey()))
			{
				return room.getKey() + " puzzle";
			}
			if (before.equals(fight) && isBossFight(before, event))
			{
				return room.getValue() + " fight";
			}
		}

		// The first phase is against the obelisk, the second against one Warden, and the third against the other.
		if (isWarden(event) && isUse(before, LAST_ROOM))
		{
			return "Wardens phase 1";
		}
		if (isWarden(event) && isWarden(before))
		{
			return "Wardens phase 2";
		}
		if (event.startsWith(GameEvent.Category.KILL_COUNT + ":") && isWarden(before) && wardens == 2)
		{
			return "Wardens phase 3";
		}
		return shorten(step.getName());
	}

	/**
	 * Tells which splits end with the death of a boss, although the next event of the route is only the entrance after it.
	 *
	 * @param before the key of the event that begins the split
	 * @param event the key of the event that ends it
	 */
	static boolean isBossFight(@Nullable String before, @Nullable String event)
	{
		return before != null && event != null
			&& BOSSES.values().stream().anyMatch(boss -> before.equals(START + boss + FIGHT))
			&& (event.startsWith(USE) && event.contains(PATH) || isUse(event, LAST_ROOM));
	}

	/**
	 * @return whether the game says with this event that the boss of a split is dead
	 */
	static boolean isDeath(GameEvent event, String before)
	{
		return event.getCategory() == GameEvent.Category.STEP && event.getName().startsWith(ChatEvents.CHALLENGE_COMPLETE)
			&& before.equals(START + event.getName().substring(ChatEvents.CHALLENGE_COMPLETE.length()) + FIGHT);
	}

	private static boolean isUse(String key, String target)
	{
		return key.startsWith(USE) && key.endsWith(target);
	}

	private static boolean isWarden(@Nullable String key)
	{
		return key != null && key.startsWith(START) && key.endsWith(WARDEN);
	}

	/**
	 * Shortens the wording of the game, so that the name fits next to its times. It still says that a fight only starts.
	 */
	private static String shorten(String name)
	{
		return name.replaceFirst("^((?:\\d+\\. )?)Quick-Enter ", "$1").replaceFirst(FIGHT + "$", " start");
	}
}
