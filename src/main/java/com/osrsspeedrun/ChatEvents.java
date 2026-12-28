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

	/**
	 * @return the text to show for this message, or null if it is not an event
	 */
	@Nullable
	static String parse(String message)
	{
		String text = FORMATTING.matcher(message).replaceAll("").trim();

		Matcher item = COLLECTION_LOG.matcher(text);
		if (item.find())
		{
			return "Collection log: " + item.group("item");
		}

		for (Pattern pattern : new Pattern[]{COMPLETION_COUNT, COUNT})
		{
			Matcher matcher = pattern.matcher(text);
			if (matcher.find())
			{
				return "+1 " + matcher.group("name") + " (" + matcher.group("count") + ")";
			}
		}
		return null;
	}
}
