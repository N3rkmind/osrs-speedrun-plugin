package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * The best run and the fastest segments of one account. Saved as JSON, so renaming a field loses saved records.
 */
class Records
{
	/** More runs than this are not kept, which limits the size of the saved data. */
	static final int MAX_HISTORY = 50;

	private List<Split> personalBest = new ArrayList<>();
	/** The last finished runs, oldest first. */
	private List<List<Split>> history = new ArrayList<>();
	private Map<String, Integer> bestSegments = new HashMap<>();

	/**
	 * The best run, to compare splits with. If it was saved before the chest became a step, it has no time for it.
	 */
	List<Split> getPersonalBest()
	{
		return personalBest;
	}

	/**
	 * @return the splits to compare a run with, empty if there are none yet
	 */
	List<Split> getComparison(ComparisonSource source)
	{
		return source == ComparisonSource.LAST_RUN && !history.isEmpty() ? history.get(history.size() - 1) : personalBest;
	}

	/**
	 * @return at most this many of the last finished runs, oldest first
	 */
	List<List<Split>> getHistory(int count)
	{
		return List.copyOf(history.subList(Math.max(0, history.size() - count), history.size()));
	}

	/**
	 * @return whether there is a best time for a whole run, chest included
	 */
	boolean hasPersonalBest()
	{
		return personalBest.size() == Step.values().length;
	}

	/**
	 * Records the segment that ends with the split at this position.
	 *
	 * @return whether it is the fastest so far
	 */
	boolean addSegment(List<Split> splits, int position)
	{
		int start = position == 0 ? 0 : splits.get(position - 1).getTicks();
		int segment = splits.get(position).getTicks() - start;

		String key = segmentKey(position, splits.get(position).getStep());
		Integer best = bestSegments.get(key);
		if (best != null && best <= segment)
		{
			return false;
		}
		bestSegments.put(key, segment);
		return true;
	}

	/**
	 * The final time if every step left were done in its fastest segment, or null if one of them has none yet.
	 */
	@Nullable
	Integer getBestPossibleTime(List<Split> splits, int ticks, List<Step> remaining)
	{
		int time = splits.isEmpty() ? 0 : last(splits);
		for (int i = 0; i < remaining.size(); i++)
		{
			Integer best = bestSegments.get(segmentKey(splits.size() + i, remaining.get(i)));
			if (best == null)
			{
				return null;
			}
			// A segment that already took longer than its best can no longer match it.
			time = i == 0 ? Math.max(time + best, ticks) : time + best;
		}
		return time;
	}

	private static String segmentKey(int position, Step step)
	{
		// Only the first segment has no travel from another room, so each position has its own record.
		return position + ":" + step.name();
	}

	/**
	 * @return whether the finished run is a new personal best
	 */
	boolean addRun(List<Split> splits)
	{
		history.add(new ArrayList<>(splits));
		if (history.size() > MAX_HISTORY)
		{
			history.remove(0);
		}
		if (hasPersonalBest() && last(personalBest) <= last(splits))
		{
			return false;
		}
		personalBest = new ArrayList<>(splits);
		return true;
	}

	/**
	 * @return whether data read from the config can be used
	 */
	boolean isValid()
	{
		return personalBest != null
			&& bestSegments != null
			&& history != null
			&& areValid(personalBest)
			&& history.stream().allMatch(run -> run != null && areValid(run));
	}

	private static boolean areValid(List<Split> splits)
	{
		return splits.size() <= Step.values().length
			&& splits.stream().allMatch(split -> split != null && split.getStep() != null);
	}

	private static int last(List<Split> splits)
	{
		return splits.get(splits.size() - 1).getTicks();
	}
}
