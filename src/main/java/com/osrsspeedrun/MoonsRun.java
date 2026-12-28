package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/**
 * Follows one Moons of Peril run from the state of the game on each tick.
 */
class MoonsRun
{
	enum Phase
	{
		WAITING,
		RUNNING,
		FINISHED
	}

	enum Event
	{
		NONE,
		STARTED,
		SPLIT,
		FINISHED,
		CANCELLED
	}

	@Getter
	private Phase phase = Phase.WAITING;
	@Getter
	private int ticks;
	private final List<Split> splits = new ArrayList<>();
	private final Map<Moon, Integer> killsAtStart = new EnumMap<>(Moon.class);

	// A run can only start by walking into a boss room, so the player must first be seen outside with no Moon defeated.
	private boolean armed;
	private boolean defeatedFlagSeen;

	List<Split> getSplits()
	{
		return Collections.unmodifiableList(splits);
	}

	boolean isDone(Step step)
	{
		return splits.stream().anyMatch(split -> split.getStep() == step);
	}

	/**
	 * Forgets the current run. The next one starts at the next entry into a boss room.
	 */
	void reset()
	{
		phase = Phase.WAITING;
		ticks = 0;
		splits.clear();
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
				splits.add(new Split(moon.getStep(), ticks));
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
				splits.add(new Split(Step.CHEST, ticks));
				phase = Phase.FINISHED;
				armed = false;
				return Event.FINISHED;
			}
			reset();
			return Event.CANCELLED;
		}

		return split ? Event.SPLIT : Event.NONE;
	}
}
