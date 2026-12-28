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
	 * Lists the defeated Moons in the order of this run, then the others in the order of the personal best.
	 * The Moons can be fought in any order, so times are compared by position: first Moon with first Moon, and so on.
	 */
	static List<SplitRow> build(MoonsRun run, List<Split> comparison, Set<Moon> goldSplits)
	{
		List<SplitRow> rows = new ArrayList<>();
		for (Split split : run.getSplits())
		{
			String delta = "";
			Color color = Color.WHITE;
			if (!comparison.isEmpty())
			{
				int difference = split.getTicks() - comparison.get(rows.size()).getTicks();
				delta = TimeFormat.delta(difference);
				color = difference <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;
				if (goldSplits.contains(split.getMoon()))
				{
					color = SplitsPainter.GOLD;
				}
			}
			rows.add(new SplitRow(split.getMoon().getDisplayName(), delta, color, TimeFormat.ticks(split.getTicks()), true, false));
		}

		Set<Moon> remaining = new LinkedHashSet<>();
		comparison.forEach(split -> remaining.add(split.getMoon()));
		remaining.addAll(List.of(Moon.values()));
		remaining.removeIf(run::isDefeated);

		boolean current = run.getPhase() == MoonsRun.Phase.RUNNING;
		for (Moon moon : remaining)
		{
			String time = comparison.isEmpty() ? "-" : TimeFormat.ticks(comparison.get(rows.size()).getTicks());
			rows.add(new SplitRow(moon.getDisplayName(), "", Color.WHITE, time, false, current));
			current = false;
		}
		return rows;
	}
}
