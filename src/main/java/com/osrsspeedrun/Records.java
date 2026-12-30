package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Value;

/**
 * The best run and the fastest segments of one account on one route. Saved as JSON, so renaming a field loses saved records.
 */
class Records
{
	/** The most runs that can be kept, which limits the size of the saved data. */
	static final int MAX_HISTORY = 25;

	private List<Split> personalBest = new ArrayList<>();
	/** The last finished runs, oldest first. */
	private List<List<Split>> history = new ArrayList<>();
	private Map<String, Integer> bestSegments = new HashMap<>();
	/** The version of the route all of these were timed with, see {@link Route#getVersion}. The first one was saved without it. */
	private int version = 1;
	/** What was timed with the versions before, oldest first. Nothing is compared with it. */
	@Getter
	private List<Outdated> outdated = new ArrayList<>();

	/** The times of an earlier version of a route, whose steps can differ from those of today. */
	@Value
	static class Outdated
	{
		int version;
		List<Split> personalBest;
		List<List<Split>> history;
	}

	/**
	 * Sets the times of an earlier version apart, and starts over.
	 *
	 * @param current the version the route has now
	 */
	void update(int current)
	{
		if (version >= current)
		{
			return;
		}
		if (outdated != null && personalBest != null && history != null && !personalBest.isEmpty())
		{
			outdated.add(new Outdated(version, personalBest, history));
		}
		personalBest = new ArrayList<>();
		history = new ArrayList<>();
		bestSegments = new HashMap<>();
		version = current;
	}

	/**
	 * The best run, to compare splits with. If it was saved before the chest became a step, it has no time for it.
	 */
	List<Split> getPersonalBest()
	{
		return personalBest;
	}

	/**
	 * @param averageSize how many of the last runs the average is made of
	 * @param rooms those of the route, whose times are only averaged with their own
	 * @return the splits to compare a run with, empty if there are none yet
	 */
	List<Split> getComparison(ComparisonSource source, int averageSize, Rooms rooms)
	{
		if (history.isEmpty() || source == ComparisonSource.PERSONAL_BEST)
		{
			return personalBest;
		}
		return source == ComparisonSource.LAST_RUN ? history.get(history.size() - 1) : average(getHistory(averageSize), rooms);
	}

	/**
	 * Averages the time at each position, with the rooms of every run in the order of the last one.
	 */
	private static List<Split> average(List<List<Split>> history, Rooms rooms)
	{
		List<Split> average = new ArrayList<>();
		List<Split> lastRun = history.get(history.size() - 1);
		List<List<Split>> runs = history.stream().map(run -> rooms.arrangeLike(run, lastRun))
			.filter(run -> isTimedLike(run, lastRun))
			.collect(Collectors.toList());
		for (int i = 0; i < lastRun.size(); i++)
		{
			int position = i;
			List<Split> known = runs.stream().map(run -> run.get(position)).filter(split -> !split.isMissed()).collect(Collectors.toList());
			List<Split> used = known.isEmpty() ? List.of(lastRun.get(i)) : known;
			int ticks = (int) Math.round(used.stream().mapToInt(Split::getTicks).average().orElse(0));
			Split split = lastRun.get(i).withTicks(ticks);
			if (lastRun.get(i).isKill())
			{
				split = split.asKill((int) Math.round(used.stream().mapToInt(Split::getNextStart).average().orElse(ticks)));
			}
			average.add(known.isEmpty() ? split.asMissed() : split);
		}
		return average;
	}

	/**
	 * @return whether both runs have the ways between the rooms in the same splits
	 */
	private static boolean isTimedLike(List<Split> run, List<Split> other)
	{
		return run.size() == other.size() && IntStream.range(0, run.size())
			.allMatch(i -> run.get(i).isKill() == other.get(i).isKill() || run.get(i).isMissed() || other.get(i).isMissed());
	}

	/**
	 * @return at most this many of the last finished runs, oldest first
	 */
	List<List<Split>> getHistory(int count)
	{
		// More of them can have been saved, or chosen in the settings, before the limit was lowered.
		return List.copyOf(history.subList(Math.max(0, history.size() - Math.min(count, MAX_HISTORY)), history.size()));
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
	 * @param key the record it belongs to
	 * @return whether it is the fastest so far
	 */
	boolean addSegment(List<Split> splits, int position, String key)
	{
		Integer segment = SplitRows.segment(splits, position);
		if (segment == null)
		{
			return false;
		}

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
	 *
	 * @param remaining the keys of the segments left
	 */
	@Nullable
	Integer getBestPossibleTime(List<Split> splits, int ticks, List<String> remaining)
	{
		int time = splits.isEmpty() ? 0 : last(splits);
		for (int i = 0; i < remaining.size(); i++)
		{
			Integer best = bestSegments.get(remaining.get(i));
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
	 * The time of a run made of the fastest segments with these keys, or null if one of them has none yet.
	 */
	@Nullable
	Integer getSumOfBest(List<String> keys)
	{
		return getBestPossibleTime(List.of(), 0, keys);
	}

	static String segmentKey(int position, String step)
	{
		// Only the first segment has no travel from another room, so each position has its own record.
		return position + ":" + step;
	}

	/**
	 * @param keep how many of the last runs to keep, with this one
	 * @return whether the finished run is a new personal best
	 */
	boolean addRun(List<Split> splits, int keep)
	{
		history.add(new ArrayList<>(splits));
		keepLast(keep);
		if (personalBest.size() == splits.size() && last(personalBest) <= last(splits))
		{
			return false;
		}
		personalBest = new ArrayList<>(splits);
		return true;
	}

	/**
	 * Erases all but the last runs. The personal best and the fastest segments stay, because they are saved apart.
	 *
	 * @return whether there was anything to erase
	 */
	boolean keepLast(int count)
	{
		List<List<Split>> older = history.subList(0, Math.max(0, history.size() - Math.min(count, MAX_HISTORY)));
		boolean erased = !older.isEmpty();
		older.clear();
		return erased;
	}

	/**
	 * Takes back a finished run, for a time that is wrong. The personal best and the fastest segments are then those of
	 * the runs that are left, if they were from this one.
	 *
	 * @param which finds the run. Only the last one it is true for is removed
	 */
	void removeRun(Predicate<List<Split>> which, Rooms rooms)
	{
		int position = history.size() - 1;
		while (position >= 0 && !which.test(history.get(position)))
		{
			position--;
		}
		if (position < 0)
		{
			return;
		}
		List<Split> removed = history.remove(position);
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
			String key = getSegmentKey(removed, i, rooms);
			if (!bestSegments.containsKey(key) || !bestSegments.get(key).equals(SplitRows.segment(removed, i)))
			{
				continue;
			}
			bestSegments.remove(key);
			for (List<Split> run : left)
			{
				// The same room can be at another position there.
				for (int j = 0; j < run.size(); j++)
				{
					if (SplitRows.segment(run, j) != null && getSegmentKey(run, j, rooms).equals(key))
					{
						bestSegments.merge(key, SplitRows.segment(run, j), Math::min);
					}
				}
			}
		}
	}

	static String getSegmentKey(List<Split> run, int position, Rooms rooms)
	{
		List<Integer> order = rooms.isFlexible() ? rooms.getOrder(run) : null;
		return order == null ? segmentKey(position, run.get(position).getStep())
			: rooms.getSegmentKey(order, position + 1, run.get(position).isKill(), position > 0 && run.get(position - 1).isKill());
	}

	/**
	 * @return whether data read from the config can be used for this route
	 */
	boolean isValid(Route route)
	{
		return personalBest != null
			&& bestSegments != null
			&& history != null
			&& outdated != null
			&& outdated.stream().allMatch(old -> old != null && old.getPersonalBest() != null && !old.getPersonalBest().isEmpty())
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
