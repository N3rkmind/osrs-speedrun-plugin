package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * How long one step took in each of the last runs, oldest first, and in the personal best. Times are in game ticks.
 */
@Value
class SplitHistory
{
	List<Integer> times;

	/** Kept even when the personal best is older than the runs shown. */
	@Nullable
	Integer personalBest;

	static SplitHistory of(Step step, List<List<Split>> runs, List<Split> personalBest)
	{
		List<Integer> times = new ArrayList<>();
		for (List<Split> run : runs)
		{
			Integer time = timeOf(step, run);
			if (time != null)
			{
				times.add(time);
			}
		}
		return new SplitHistory(List.copyOf(times), timeOf(step, personalBest));
	}

	/**
	 * @return how long this step took on its own, or null if this run does not have it
	 */
	@Nullable
	static Integer timeOf(Step step, List<Split> run)
	{
		for (int i = 0; i < run.size(); i++)
		{
			if (run.get(i).getStep().equals(step.getId()))
			{
				return SplitRows.segment(run, i);
			}
		}
		return null;
	}

	int getBest()
	{
		return times.stream().mapToInt(Integer::intValue).min().orElse(0);
	}

	int getWorst()
	{
		return times.stream().mapToInt(Integer::intValue).max().orElse(0);
	}

	int getAverage()
	{
		return (int) Math.round(times.stream().mapToInt(Integer::intValue).average().orElse(0));
	}
}
