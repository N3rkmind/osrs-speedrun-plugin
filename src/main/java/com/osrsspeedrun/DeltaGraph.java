package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.Value;

/**
 * How far ahead or behind the comparison the run was at each split, and is now. Times are in game ticks.
 */
@Value
class DeltaGraph
{
	static final DeltaGraph EMPTY = new DeltaGraph(List.of(), 0, 0);

	// The smallest scale, so that a gap of a second does not fill the whole graph.
	private static final int MIN_DELTA = 10;

	@Value
	static class Point
	{
		int ticks;
		/** Negative when ahead. */
		int delta;
		boolean gold;
		/** The current moment instead of a split. */
		boolean live;
	}

	List<Point> points;
	int maxTicks;
	int maxDelta;

	/**
	 * @return whether there is a run to compare with
	 */
	boolean isAvailable()
	{
		return maxTicks > 0;
	}

	/**
	 * @return the gap now, or at the end of a finished run
	 */
	int getLatestDelta()
	{
		return points.isEmpty() ? 0 : points.get(points.size() - 1).getDelta();
	}

	static DeltaGraph build(Run run, List<Split> comparison, Set<String> goldSplits)
	{
		if (comparison.isEmpty())
		{
			return EMPTY;
		}

		List<Point> points = new ArrayList<>();
		List<Split> splits = run.getSplits();
		int delta = 0;
		for (int i = 0; i < splits.size() && i < comparison.size(); i++)
		{
			Split split = splits.get(i);
			if (split.isMissed() || comparison.get(i).isMissed())
			{
				continue;
			}
			delta = split.getTicks() - comparison.get(i).getTicks();
			points.add(new Point(split.getTicks(), delta, goldSplits.contains(split.getStep()), false));
		}

		if (run.getPhase() == Run.Phase.RUNNING && splits.size() < comparison.size())
		{
			// Until the next split is late, there is no telling whether time was gained, so the gap stays as it was.
			int late = run.getTicks() - comparison.get(splits.size()).getTicks();
			points.add(new Point(run.getTicks(), Math.max(delta, late), false, true));
		}

		int maxTicks = Math.max(run.getTicks(), comparison.get(comparison.size() - 1).getTicks());
		int maxDelta = points.stream().mapToInt(point -> Math.abs(point.getDelta())).max().orElse(0);
		return new DeltaGraph(List.copyOf(points), maxTicks, Math.max(MIN_DELTA, maxDelta));
	}
}
