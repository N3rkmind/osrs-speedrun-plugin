package com.osrsspeedrun;

import com.google.gson.annotations.SerializedName;
import javax.annotation.Nullable;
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
	/** If the step was missed, this is when the one after it happened. */
	int ticks;
	/** Whether the step was not noticed, or null if it was. */
	@Nullable
	Boolean missed;

	Split(String step, int ticks)
	{
		this(step, ticks, null);
	}

	private Split(String step, int ticks, @Nullable Boolean missed)
	{
		this.step = step;
		this.ticks = ticks;
		this.missed = missed;
	}

	static Split missed(String step, int ticks)
	{
		return new Split(step, ticks, true);
	}

	boolean isMissed()
	{
		return Boolean.TRUE.equals(missed);
	}
}
