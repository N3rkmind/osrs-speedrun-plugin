package com.osrsspeedrun;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;

@UtilityClass
class SplitRows
{
	/**
	 * Lists the finished steps in the order of this run, then the others in the order of the comparison.
	 * The Moons can be fought in any order, so times are compared by position: first Moon with first Moon, and so on.
	 */
	static List<SplitRow> build(Run run, Route route, List<Split> comparison, Set<String> goldSplits, TimeFormat format, SplitTimes times)
	{
		List<SplitRow> rows = new ArrayList<>();
		List<Split> splits = run.getSplits();
		for (int i = 0; i < splits.size(); i++)
		{
			Split split = splits.get(i);
			String delta = "";
			Color color = Color.WHITE;
			if (i < comparison.size())
			{
				int difference = times.of(splits, i) - times.of(comparison, i);
				delta = format.delta(difference);
				color = difference <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;
				if (goldSplits.contains(split.getStep()))
				{
					color = SplitsPainter.GOLD;
				}
			}
			rows.add(new SplitRow(route.getStep(split.getStep()), delta, color, format.ticks(times.of(splits, i)), true, false));
		}

		boolean current = run.getPhase() == Run.Phase.RUNNING;
		for (Step step : remaining(run, route, comparison))
		{
			String time = rows.size() < comparison.size() ? format.ticks(times.of(comparison, rows.size())) : "-";
			rows.add(new SplitRow(step, "", Color.WHITE, time, false, current));
			current = false;
		}
		return rows;
	}

	/**
	 * The steps left, in the order they are expected.
	 */
	static List<Step> remaining(Run run, Route route, List<Split> comparison)
	{
		Set<Step> remaining = new LinkedHashSet<>();
		comparison.forEach(split -> remaining.add(route.getStep(split.getStep())));
		remaining.addAll(route.getSteps());
		remaining.removeIf(run::isDone);
		return new ArrayList<>(remaining);
	}

	/**
	 * The time gained or lost in the last finished segment alone, or null if there is nothing to compare it with.
	 */
	@Nullable
	static Integer previousSegment(Run run, List<Split> comparison)
	{
		int last = run.getSplits().size() - 1;
		if (last < 0 || last >= comparison.size())
		{
			return null;
		}
		return segment(run.getSplits(), last) - segment(comparison, last);
	}

	/**
	 * How long the current split took in the comparison, or null if it has none.
	 */
	@Nullable
	static Integer currentSegment(Run run, List<Split> comparison)
	{
		int position = run.getSplits().size();
		return run.getPhase() == Run.Phase.RUNNING && position < comparison.size() ? segment(comparison, position) : null;
	}

	static int segment(List<Split> splits, int position)
	{
		return splits.get(position).getTicks() - (position == 0 ? 0 : splits.get(position - 1).getTicks());
	}
}
