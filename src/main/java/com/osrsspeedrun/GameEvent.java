package com.osrsspeedrun;

import lombok.Value;

/**
 * Something the player just did, with the text to show for it.
 */
@Value
class GameEvent
{
	enum Category
	{
		/** A step inside an activity, such as one of the three Moons. It has no count of its own. */
		STEP,
		/** A finished activity that the game counts. */
		KILL_COUNT,
		LAP,
		COLLECTION_LOG
	}

	Category category;
	String text;
}
