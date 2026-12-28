package com.osrsspeedrun;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Value;

/**
 * Something the player just did, with the text to show for it.
 */
@Value
class GameEvent
{
	@Getter
	@RequiredArgsConstructor
	enum Category
	{
		/** A step inside an activity, such as one of the three Moons. It has no count of its own. */
		STEP(new Color(0x7FD4FF)),
		/** A finished activity that the game counts. */
		KILL_COUNT(new Color(0xFFD23F)),
		LAP(new Color(0x3DDC6B)),
		COLLECTION_LOG(new Color(0xE29BFF));

		private final Color color;
	}

	Category category;
	String text;
}
