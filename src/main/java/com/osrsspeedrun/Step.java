package com.osrsspeedrun;

import javax.annotation.Nullable;
import lombok.Value;

/**
 * One split of a route. Records refer to its id, so changing an id loses saved records.
 */
@Value
class Step
{
	static final Step ECLIPSE = new Step("ECLIPSE", "Eclipse Moon", null);
	static final Step BLUE = new Step("BLUE", "Blue Moon", null);
	static final Step BLOOD = new Step("BLOOD", "Blood Moon", null);
	static final Step CHEST = new Step("CHEST", "Lunar Chest", null);

	String id;
	String name;
	/** The key of the event that completes this step, or null in the built-in route. */
	@Nullable
	String event;
}
