package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import lombok.Getter;
import lombok.Value;

/**
 * Follows one run of a custom route. Its steps must happen in order, and any other event is ignored.
 * If a lap starts at the end of another, the end of one is also the start of the next.
 */
class CustomRun extends Run
{
	private final Route route;
	private final boolean lap;
	/** Everything that happened since the start, also what is no split. */
	@Getter
	private final List<Past> past = new ArrayList<>();
	/** Whether the player only attacked since the start. */
	private boolean onlyAttacks;

	/** Something that happened this many ticks after the start. */
	@Value
	static class Past
	{
		int ticks;
		GameEvent event;
	}

	CustomRun(Route route)
	{
		this.route = route;
		lap = route.isLap();
	}

	/**
	 * Counts a game tick. The events of that tick come after it.
	 */
	void tick()
	{
		if (phase == Phase.RUNNING)
		{
			ticks++;
		}
	}

	Event update(GameEvent event)
	{
		Event result = advance(event);
		if (phase != Phase.WAITING)
		{
			past.add(new Past(ticks, event));
			onlyAttacks &= event.isAttack();
		}
		return result;
	}

	/**
	 * Goes through what happened in a run of another route with the same start, as if it had been one of this route.
	 *
	 * @param onEvent called with what each event does in this run
	 */
	void replay(List<Past> events, int until, Consumer<Event> onEvent)
	{
		for (Past each : events)
		{
			advanceTo(each.getTicks());
			onEvent.accept(update(each.getEvent()));
		}
		advanceTo(until);
	}

	private void advanceTo(int until)
	{
		while (phase == Phase.RUNNING && ticks < until)
		{
			tick();
		}
	}

	private Event advance(GameEvent event)
	{
		String key = event.getKey();
		if (phase == Phase.RUNNING)
		{
			Step next = route.getSteps().get(splits.size());
			if (key.equals(next.getEvent()))
			{
				splits.add(new Split(next.getId(), ticks));
				if (splits.size() < route.getSteps().size())
				{
					return Event.SPLIT;
				}
				phase = Phase.FINISHED;
				return Event.FINISHED;
			}
			if (!lap)
			{
				// Before the first split, the same start again means a new attempt. More attacks are still the same fight.
				if (!splits.isEmpty() || onlyAttacks && event.isAttack())
				{
					return Event.NONE;
				}
			}
			else if (key.equals(route.getFinishEvent()) && !isChained())
			{
				// The lap ended without one of its steps, so it cannot be compared.
				reset();
				return Event.CANCELLED;
			}
			else if (route.getSteps().stream().anyMatch(step -> key.equals(step.getEvent())) && !key.equals(route.getFinishEvent()))
			{
				return Event.NONE;
			}
		}

		if (!key.equals(route.getStartEvent()))
		{
			return Event.NONE;
		}
		start();
		return Event.STARTED;
	}

	private boolean isChained()
	{
		return lap && route.getStartEvent().equals(route.getFinishEvent());
	}

	/**
	 * Starts the next lap at the end of this one, if that is where it starts.
	 *
	 * @return whether the next lap started
	 */
	boolean startNextLap()
	{
		if (isChained())
		{
			start();
		}
		return isChained();
	}

	boolean isLap()
	{
		return lap;
	}

	private void start()
	{
		reset();
		past.clear();
		onlyAttacks = true;
		phase = Phase.RUNNING;
	}
}
