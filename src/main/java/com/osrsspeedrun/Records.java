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

	List<Split> getPersonalBest()
	{
		return personalBest;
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
		String key = position + ":" + splits.get(position).getMoon().name();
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
		if (!personalBest.isEmpty() && last(personalBest) <= last(splits))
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
			&& (personalBest.isEmpty() || personalBest.size() == Moon.values().length)
			&& personalBest.stream().allMatch(split -> split != null && split.getMoon() != null);
	}

	private static int last(List<Split> splits)
	{
		return splits.get(splits.size() - 1).getTicks();
	}
}
