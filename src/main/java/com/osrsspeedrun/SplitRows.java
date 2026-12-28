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
	static List<SplitRow> build(Run run, Route route, List<Split> comparison, Set<String> goldSplits, TimeFormat format)
	{
		List<SplitRow> rows = new ArrayList<>();
		for (Split split : run.getSplits())
		{
			String delta = "";
			Color color = Color.WHITE;
			if (rows.size() < comparison.size())
			{
				int difference = split.getTicks() - comparison.get(rows.size()).getTicks();
				delta = format.delta(difference);
				color = difference <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;
				if (goldSplits.contains(split.getStep()))
				{
					color = SplitsPainter.GOLD;
				}
			}
			rows.add(new SplitRow(route.getStep(split.getStep()), delta, color, format.ticks(split.getTicks()), true, false));
		}

		boolean current = run.getPhase() == Run.Phase.RUNNING;
		for (Step step : remaining(run, route, comparison))
		{
			String time = rows.size() < comparison.size() ? format.ticks(comparison.get(rows.size()).getTicks()) : "-";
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

	static int segment(List<Split> splits, int position)
	{
		return splits.get(position).getTicks() - (position == 0 ? 0 : splits.get(position - 1).getTicks());
	}
}
