package com.osrsspeedrun;

import lombok.Value;

/**
 * The end of a run, celebrated over the game for a while.
 */
@Value
class Finish
{
	long nanos;
	boolean personalBest;
	/** Whether the time was saved. */
	boolean counted;
	/** The gap to the previous personal best, or what else there is to say. */
	String detail;

	long getAgeMillis()
	{
		return (System.nanoTime() - nanos) / 1_000_000;
	}
}
