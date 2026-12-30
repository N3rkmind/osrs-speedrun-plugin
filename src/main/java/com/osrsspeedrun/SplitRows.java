package com.osrsspeedrun;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;

@UtilityClass
class SplitRows
{
	/**
	 * Lists the finished steps in the order of this run, then the others in the order of the comparison.
	 * Times are compared by position, so the rooms of the comparison must already be in that order.
	 *
	 * @param chosenNames what the player calls each split of a custom route in its usual order, see {@link RouteDetails#getSplitNames}
	 */
	static List<SplitRow> build(Run run, Route route, List<Split> comparison, Set<String> goldSplits, TimeFormat format, SplitTimes times, List<String> chosenNames)
	{
		List<SplitRow> rows = new ArrayList<>();
		List<Split> splits = run.getSplits();
		List<Step> steps = splits.stream().map(route::getStep).collect(Collectors.toList());
		steps.addAll(remaining(run, route, comparison));
		String start = run instanceof CustomRun ? ((CustomRun) run).getStartKey() : null;
		List<String> names = SplitNames.of(start, steps);
		List<String> ends = SplitNames.getEnds(start, steps);
		if (run instanceof CustomRun && chosenNames.size() == names.size())
		{
			List<String> chosen = ((CustomRun) run).arrangeSegments(chosenNames);
			for (int i = 0; i < names.size(); i++)
			{
				if (chosen.get(i) != null)
				{
					names.set(i, chosen.get(i));
				}
			}
		}
		for (int i = 0; i < splits.size(); i++)
		{
			Split split = splits.get(i);
			String delta = "";
			Color color = Color.WHITE;
			Integer time = times.of(splits, i);
			Integer other = i < comparison.size() ? times.of(comparison, i) : null;
			if (time != null && other != null)
			{
				int difference = time - other;
				delta = format.delta(difference);
				color = difference <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;
				if (goldSplits.contains(split.getStep()))
				{
					color = SplitsPainter.GOLD;
				}
			}
			rows.add(new SplitRow(steps.get(i), names.get(i), ends.get(i), delta, color, describe(time, format), true, false));
		}

		boolean current = run.getPhase() == Run.Phase.RUNNING;
		for (int i = splits.size(); i < steps.size(); i++)
		{
			String time = describe(rows.size() < comparison.size() ? times.of(comparison, rows.size()) : null, format);
			rows.add(new SplitRow(steps.get(i), names.get(i), ends.get(i), "", Color.WHITE, time, false, current));
			current = false;
		}
		return rows;
	}

	private static String describe(@Nullable Integer ticks, TimeFormat format)
	{
		return ticks == null ? "-" : format.ticks(ticks);
	}

	/**
	 * The steps left, in the order they are expected.
	 */
	static List<Step> remaining(Run run, Route route, List<Split> comparison)
	{
		if (run instanceof CustomRun)
		{
			return ((CustomRun) run).getMissing();
		}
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
		Integer time = segment(run.getSplits(), last);
		Integer other = segment(comparison, last);
		return time == null || other == null ? null : Integer.valueOf(time - other);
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

	/**
	 * How long the split at this position took on its own, or null if it or the one before was missed.
	 */
	@Nullable
	static Integer segment(List<Split> splits, int position)
	{
		if (splits.get(position).isMissed() || position > 0 && splits.get(position - 1).isMissed())
		{
			return null;
		}
		return splits.get(position).getTicks() - (position == 0 ? 0 : splits.get(position - 1).getTicks());
	}
}
