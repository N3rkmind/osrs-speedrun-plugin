package com.osrsspeedrun;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;

/**
 * Recognizes the game messages that mean something was completed.
 */
@UtilityClass
class ChatEvents
{
	private static final Pattern FORMATTING = Pattern.compile("<[^>]*>|@[a-z0-9_]+@");
	private static final Pattern COUNT = Pattern.compile("^Your (?:subdued |completed )?(?<name>.+?) count is: ?(?<count>[\\d,]+)");
	private static final Pattern COMPLETION_COUNT = Pattern.compile("^Your completion count for (?<name>.+?) is: ?(?<count>[\\d,]+)");
	private static final Pattern COLLECTION_LOG = Pattern.compile("^New item added to your collection log: (?<item>.+?)\\.?$");

	private static final Pattern CHALLENGE = Pattern.compile("^Challenge started: (?<room>.+?)\\.?$");

	private static final Pattern CHALLENGE_OVER = Pattern.compile("^Challenge complete: (?<room>.+?)\\.(?: |$)");

	/** How the name of an event starts when a room of a raid begins. */
	static final String CHALLENGE_STARTED = "Challenge started: ";
	/** And when one is over: its puzzle is solved, or its boss is dead. */
	static final String CHALLENGE_COMPLETE = "Challenge complete: ";

	/** The name of the event when the Lunar Chest is opened. */
	static final String MOONS_KC = "Moons of Peril KC";

	private static final String LAP = " lap";
	private static final Pattern COUNTED_WORD = Pattern.compile(" (?:kill|completion)$");

	/**
	 * @return the event this message announces, or null if there is none
	 */
	@Nullable
	static GameEvent parse(String message)
	{
		String text = FORMATTING.matcher(message).replaceAll("").trim();

		Matcher item = COLLECTION_LOG.matcher(text);
		if (item.find())
		{
			return new GameEvent(GameEvent.Category.COLLECTION_LOG, "Collection log: " + item.group("item"));
		}

		Matcher challenge = CHALLENGE.matcher(text);
		if (challenge.find())
		{
			return new GameEvent(GameEvent.Category.START, CHALLENGE_STARTED + challenge.group("room"));
		}

		Matcher over = CHALLENGE_OVER.matcher(text);
		if (over.find())
		{
			return new GameEvent(GameEvent.Category.STEP, CHALLENGE_COMPLETE + over.group("room"));
		}

		for (Pattern pattern : new Pattern[]{COMPLETION_COUNT, COUNT})
		{
			Matcher matcher = pattern.matcher(text);
			if (matcher.find())
			{
				return counted(matcher.group("name"), matcher.group("count"));
			}
		}
		return null;
	}

	private static GameEvent counted(String name, String count)
	{
		if (name.endsWith(LAP))
		{
			return new GameEvent(GameEvent.Category.LAP, name, count);
		}

		// The three Moons are one boss, and it counts when the chest is opened.
		String event = name.equals("Lunar Chest") ? MOONS_KC : COUNTED_WORD.matcher(name).replaceFirst("") + " KC";
		return new GameEvent(GameEvent.Category.KILL_COUNT, event, count);
	}
}
