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

	/**
	 * When the player entered the next room, for a boss fight that ended with the death of the boss. The way there is part of
	 * the split after it. Null for any other split, and for fights saved before the plugin noticed the death.
	 */
	@Nullable
	Integer left;

	Split(String step, int ticks)
	{
		this(step, ticks, null, null, null);
	}

	private Split(String step, int ticks, @Nullable Boolean missed, @Nullable Boolean start, @Nullable Integer left)
	{
		this.step = step;
		this.ticks = ticks;
		this.missed = missed;
		this.start = start;
		this.left = left;
	}

	static Split start(String step, int ticks)
	{
		return new Split(step, ticks, null, true, null);
	}

	Split asMissed()
	{
		return new Split(step, ticks, true, start, null);
	}

	Split withTicks(int ticks)
	{
		return new Split(step, ticks, null, start, null);
	}

	/**
	 * @return this split as the end of a boss fight
	 * @param left when the player entered the next room, or the time of the death if that is not known
	 */
	Split asKill(int left)
	{
		return new Split(step, ticks, missed, start, left);
	}

	/**
	 * @return whether this is the death of a boss
	 */
	boolean isKill()
	{
		return left != null;
	}

	/**
	 * @return when the part after this one began, without the way to it
	 */
	int getNextStart()
	{
		return left == null ? ticks : left;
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
