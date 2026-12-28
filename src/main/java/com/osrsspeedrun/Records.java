package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * The best run and the fastest segments of one account on one route. Saved as JSON, so renaming a field loses saved records.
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
	 * @param averageSize how many of the last runs the average is made of
	 * @return the splits to compare a run with, empty if there are none yet
	 */
	List<Split> getComparison(ComparisonSource source, int averageSize)
	{
		if (history.isEmpty() || source == ComparisonSource.PERSONAL_BEST)
		{
			return personalBest;
		}
		return source == ComparisonSource.LAST_RUN ? history.get(history.size() - 1) : average(getHistory(averageSize));
	}

	/**
	 * Averages the time at each position, since the Moons can be fought in any order. The names are those of the last run.
	 */
	private static List<Split> average(List<List<Split>> runs)
	{
		List<Split> average = new ArrayList<>();
		List<Split> lastRun = runs.get(runs.size() - 1);
		for (int i = 0; i < lastRun.size(); i++)
		{
			int position = i;
			double ticks = runs.stream().mapToInt(run -> run.get(position).getTicks()).average().orElse(0);
			average.add(new Split(lastRun.get(i).getStep(), (int) Math.round(ticks)));
		}
		return average;
	}

	/**
	 * @return at most this many of the last finished runs, oldest first
	 */
	List<List<Split>> getHistory(int count)
	{
		return List.copyOf(history.subList(Math.max(0, history.size() - count), history.size()));
	}

	/**
	 * @return whether the best run has a time for every step of the route
	 */
	boolean hasPersonalBest(Route route)
	{
		return personalBest.size() == route.getSteps().size();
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
			Integer best = bestSegments.get(segmentKey(splits.size() + i, remaining.get(i).getId()));
			if (best == null)
			{
				return null;
			}
			// A segment that already took longer than its best can no longer match it.
			time = i == 0 ? Math.max(time + best, ticks) : time + best;
		}
		return time;
	}

	/**
	 * The time of a run made of the fastest segments in this order, or null if one of them has none yet.
	 */
	@Nullable
	Integer getSumOfBest(List<Step> order)
	{
		return getBestPossibleTime(List.of(), 0, order);
	}

	private static String segmentKey(int position, String step)
	{
		// Only the first segment has no travel from another room, so each position has its own record.
		return position + ":" + step;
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
		if (personalBest.size() == splits.size() && last(personalBest) <= last(splits))
		{
			return false;
		}
		personalBest = new ArrayList<>(splits);
		return true;
	}

	/**
	 * Takes back the last finished run, for a time that is wrong. The personal best and the fastest segments are then
	 * those of the runs that are left, if they were from this one.
	 */
	void removeLastRun()
	{
		List<Split> removed = history.remove(history.size() - 1);
		if (personalBest.equals(removed))
		{
			personalBest = history.stream()
				.filter(run -> run.size() == removed.size())
				.min(Comparator.comparingInt(Records::last))
				.<List<Split>>map(ArrayList::new)
				.orElseGet(ArrayList::new);
		}

		List<List<Split>> left = new ArrayList<>(history);
		left.add(personalBest);
		for (int i = 0; i < removed.size(); i++)
		{
			String key = segmentKey(i, removed.get(i).getStep());
			if (bestSegments.getOrDefault(key, 0) != SplitRows.segment(removed, i))
			{
				continue;
			}
			bestSegments.remove(key);
			for (List<Split> run : left)
			{
				if (i < run.size() && segmentKey(i, run.get(i).getStep()).equals(key))
				{
					bestSegments.merge(key, SplitRows.segment(run, i), Math::min);
				}
			}
		}
	}

	/**
	 * @return whether data read from the config can be used for this route
	 */
	boolean isValid(Route route)
	{
		return personalBest != null
			&& bestSegments != null
			&& history != null
			&& areValid(personalBest, route)
			&& history.stream().allMatch(run -> run != null && areValid(run, route));
	}

	private static boolean areValid(List<Split> splits, Route route)
	{
		return splits.size() <= route.getSteps().size()
			&& splits.stream().allMatch(split -> split != null && route.getStep(split.getStep()) != null);
	}

	private static int last(List<Split> splits)
	{
		return splits.get(splits.size() - 1).getTicks();
	}
}
