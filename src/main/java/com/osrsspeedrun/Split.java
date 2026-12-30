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

	/**
	 * Whether this is the event that usually starts the route, in a run that another one started. The step is that of the
	 * event that did. Null in any other split.
	 */
	@Nullable
	Boolean start;

	Split(String step, int ticks)
	{
		this(step, ticks, null, null);
	}

	private Split(String step, int ticks, @Nullable Boolean missed, @Nullable Boolean start)
	{
		this.step = step;
		this.ticks = ticks;
		this.missed = missed;
		this.start = start;
	}

	static Split start(String step, int ticks)
	{
		return new Split(step, ticks, null, true);
	}

	Split asMissed()
	{
		return new Split(step, ticks, true, start);
	}

	Split withTicks(int ticks)
	{
		return new Split(step, ticks, null, start);
	}

	boolean isMissed()
	{
		return Boolean.TRUE.equals(missed);
	}

	boolean isStart()
	{
		return Boolean.TRUE.equals(start);
	}
}
