package com.osrsspeedrun;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;

@UtilityClass
class SplitRows
{
	/**
	 * Lists the finished steps in the order of this run, then the others in the order of the personal best.
	 * The Moons can be fought in any order, so times are compared by position: first Moon with first Moon, and so on.
	 */
	static List<SplitRow> build(MoonsRun run, List<Split> comparison, Set<Step> goldSplits)
	{
		List<SplitRow> rows = new ArrayList<>();
		for (Split split : run.getSplits())
		{
			String delta = "";
			Color color = Color.WHITE;
			if (rows.size() < comparison.size())
			{
				int difference = split.getTicks() - comparison.get(rows.size()).getTicks();
				delta = TimeFormat.delta(difference);
				color = difference <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;
				if (goldSplits.contains(split.getStep()))
				{
					color = SplitsPainter.GOLD;
				}
			}
			rows.add(new SplitRow(split.getStep().getDisplayName(), delta, color, TimeFormat.ticks(split.getTicks()), true, false));
		}

		Set<Step> remaining = new LinkedHashSet<>();
		comparison.forEach(split -> remaining.add(split.getStep()));
		remaining.addAll(List.of(Step.values()));
		remaining.removeIf(run::isDone);

		boolean current = run.getPhase() == MoonsRun.Phase.RUNNING;
		for (Step step : remaining)
		{
			String time = rows.size() < comparison.size() ? TimeFormat.ticks(comparison.get(rows.size()).getTicks()) : "-";
			rows.add(new SplitRow(step.getDisplayName(), "", Color.WHITE, time, false, current));
			current = false;
		}
		return rows;
	}
}
