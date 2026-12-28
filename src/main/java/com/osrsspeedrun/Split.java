package com.osrsspeedrun;

import com.google.gson.annotations.SerializedName;
import lombok.Value;

/**
 * The id of a finished step and the time since the start of the run, in game ticks.
 */
@Value
class Split
{
	// Named "moon" in the records saved before the chest became a step.
	@SerializedName("moon")
	String step;
	int ticks;
}
