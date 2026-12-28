package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The best run and the fastest segments of one account. Saved as JSON, so renaming a field loses saved records.
 */
class Records
{
	private List<Split> personalBest = new ArrayList<>();
	private Map<String, Integer> bestSegments = new HashMap<>();

	/**
	 * The best run, to compare splits with. If it was saved before the chest became a step, it has no time for it.
	 */
	List<Split> getPersonalBest()
	{
		return personalBest;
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

		// Only the first segment has no travel from another room, so each position has its own record.
		String key = position + ":" + splits.get(position).getStep().name();
		Integer best = bestSegments.get(key);
		if (best != null && best <= segment)
		{
			return false;
		}
		bestSegments.put(key, segment);
		return true;
	}

	/**
	 * @return whether the finished run is a new personal best
	 */
	boolean addRun(List<Split> splits)
	{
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
			&& personalBest.size() <= Step.values().length
			&& personalBest.stream().allMatch(split -> split != null && split.getStep() != null);
	}

	private static int last(List<Split> splits)
	{
		return splits.get(splits.size() - 1).getTicks();
	}
}
