package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Getter;

/**
 * One attempt at a route, timed in game ticks.
 */
@Getter
abstract class Run
{
	enum Phase
	{
		WAITING,
		RUNNING,
		FINISHED
	}

	enum Event
	{
		NONE,
		STARTED,
		SPLIT,
		FINISHED,
		/** The activity is over, but a step was missed, so the time does not count. */
		INCOMPLETE,
		CANCELLED
	}

	protected Phase phase = Phase.WAITING;
	protected int ticks;
	protected final List<Split> splits = new ArrayList<>();

	List<Split> getSplits()
	{
		return Collections.unmodifiableList(splits);
	}

	boolean isDone(Step step)
	{
		return splits.stream().anyMatch(split -> split.getStep().equals(step.getId()));
	}

	/**
	 * Forgets the current run and waits for the next start.
	 */
	void reset()
	{
		phase = Phase.WAITING;
		ticks = 0;
		splits.clear();
	}
}
