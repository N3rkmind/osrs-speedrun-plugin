package com.osrsspeedrun;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.AllArgsConstructor;

/**
 * The mode of a Tombs of Amascut raid, which its raid level decides.
 */
@AllArgsConstructor
enum RaidMode
{
	ENTRY("Entry"),
	NORMAL("Normal"),
	EXPERT("Expert");

	private static final int NORMAL_LEVEL = 150;
	private static final int EXPERT_LEVEL = 300;
	private static final String RAID = "tombs of amascut";

	/** What the names of its bosses, monsters and doors have in them. */
	private static final List<String> RAID_WORDS = List.of("amascut", "akkha", "ba-ba", "kephri", "zebak", "warden", "baboon",
		"osmumten", "apmeken", "scabaras", "crondis", "path of het");

	private final String name;

	/**
	 * @return the mode of a raid of this level, or null if it is 0, which it also is outside of the raid
	 */
	@Nullable
	static RaidMode ofLevel(int level)
	{
		if (level <= 0)
		{
			return null;
		}
		return level >= EXPERT_LEVEL ? EXPERT : level >= NORMAL_LEVEL ? NORMAL : ENTRY;
	}

	/**
	 * @return the only mode this route can be finished in, or null if its events do not say. The game counts each mode apart.
	 */
	@Nullable
	static RaidMode ofCount(Route route)
	{
		String count = texts(route).filter(text -> text.contains(RAID) && text.endsWith(" kc")).findFirst().orElse(null);
		if (count == null)
		{
			return null;
		}
		return count.contains("expert") ? EXPERT : count.contains("entry") ? ENTRY : NORMAL;
	}

	/**
	 * @return whether the route has something of the raid in it
	 */
	static boolean isRaid(Route route)
	{
		return texts(route).anyMatch(text -> RAID_WORDS.stream().anyMatch(text::contains));
	}

	private static Stream<String> texts(Route route)
	{
		return route.getEvents().stream().map(event -> event.getName().toLowerCase(Locale.ROOT));
	}

	@Override
	public String toString()
	{
		return name;
	}
}
