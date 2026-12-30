package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Follows one Moons of Peril run from the state of the game on each tick.
 */
class MoonsRun extends Run
{
	private final Map<Moon, Integer> killsAtStart = new EnumMap<>(Moon.class);

	// A run can only start by walking into a boss room, so the player must first be seen outside with no Moon defeated.
	private boolean armed;
	private boolean defeatedFlagSeen;

	@Override
	void reset()
	{
		super.reset();
		killsAtStart.clear();
		armed = false;
		defeatedFlagSeen = false;
	}

	Event update(MoonsState state)
	{
		return phase == Phase.RUNNING ? updateRunning(state) : updateStopped(state);
	}

	private Event updateStopped(MoonsState state)
	{
		if (!state.getDefeated().isEmpty())
		{
			armed = false;
			return Event.NONE;
		}

		if (state.getRoom() == null && !state.isInCombat())
		{
			armed = true;
			return Event.NONE;
		}

		if (!armed)
		{
			return Event.NONE;
		}

		reset();
		phase = Phase.RUNNING;
		killsAtStart.putAll(state.getKills());
		return Event.STARTED;
	}

	private Event updateRunning(MoonsState state)
	{
		ticks++;

		boolean split = false;
		for (Moon moon : Moon.values())
		{
			boolean killed = state.getKills().getOrDefault(moon, 0) > killsAtStart.getOrDefault(moon, 0);
			if (!isDone(moon.getStep()) && (killed || state.getDefeated().contains(moon)))
			{
				splits.add(new Split(moon.getStep().getId(), ticks));
				split = true;
			}
		}

		if (!state.getDefeated().isEmpty())
		{
			defeatedFlagSeen = true;
		}
		else if (defeatedFlagSeen)
		{
			// The game clears its progress when the Lunar Chest is opened.
			if (splits.size() == Moon.values().length)
			{
				splits.add(new Split(Step.CHEST.getId(), ticks));
				phase = Phase.FINISHED;
				armed = false;
				return Event.FINISHED;
			}
			reset();
			return Event.CANCELLED;
		}

		return split ? Event.SPLIT : Event.NONE;
	}

	/**
	 * Puts the Moons of a finished run in another order, to compare each with itself. Each keeps its duration, so the total
	 * stays the same. The first Moon of a run has no way from another room in its duration.
	 *
	 * @param order the ids of the steps, which can have more than the run
	 */
	static List<Split> arrange(List<Split> run, List<String> order)
	{
		List<Split> arranged = new ArrayList<>();
		int ticks = 0;
		for (String step : order)
		{
			for (int i = 0; i < run.size(); i++)
			{
				if (run.get(i).getStep().equals(step))
				{
					ticks += run.get(i).getTicks() - (i == 0 ? 0 : run.get(i - 1).getTicks());
					arranged.add(new Split(step, ticks));
				}
			}
		}
		return arranged.size() == run.size() ? arranged : run;
	}
}
