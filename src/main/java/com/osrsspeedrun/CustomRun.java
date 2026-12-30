package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Value;

/**
 * Follows one run of a custom route. Its steps must happen in order, except the two Wardens of the Tombs of Amascut, and any other event is ignored.
 * If a lap starts at the end of another, the end of one is also the start of the next.
 */
class CustomRun extends Run
{
	private static final Pattern WARDENS = Pattern.compile("(?:Elidinis'|Tumeken's) Warden");

	private final Route route;
	private final boolean lap;
	/** Everything that happened since the start, also what is no split. */
	@Getter
	private final List<Past> past = new ArrayList<>();
	/** Whether the player only attacked since the start. */
	private boolean onlyAttacks;
	/** Whether the game announced the room this run started in. */
	private boolean announced;
	/** Whether that announcement started the run, because the use that led to the room went unnoticed. */
	private boolean useMissed;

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
			Step next = findNext(event);
			if (next != null)
			{
				skipUses(next);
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
				if (isOver(event))
				{
					phase = Phase.FINISHED;
					return Event.INCOMPLETE;
				}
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

		if (!event.completes(route.getStartEvent()))
		{
			return Event.NONE;
		}
		boolean announcement = !key.equals(route.getStartEvent());
		if (phase == Phase.RUNNING && announcement && !announced)
		{
			// The use that led here already started the run, as the player entered.
			announced = true;
			return Event.NONE;
		}
		if (phase == Phase.RUNNING && !announcement && useMissed)
		{
			// Only noticed after the announcement it led to.
			return Event.NONE;
		}
		start();
		announced = announcement;
		useMissed = announcement;
		return Event.STARTED;
	}

	/**
	 * @return the steps that did not happen yet, in the order of the route
	 */
	List<Step> getMissing()
	{
		return route.getSteps().stream().filter(step -> !isDone(step)).collect(Collectors.toList());
	}

	/**
	 * @return the step this event completes now, or null if it is not its turn
	 */
	@Nullable
	private Step findNext(GameEvent event)
	{
		List<Step> missing = getMissing();
		Step next = findNext(event, missing);
		if (next != null || lap || isUse(event.getKey()))
		{
			return next;
		}
		// The use of something can go unnoticed. What the game announces after it shows that the run went on.
		int uses = 0;
		while (uses < missing.size() && isUse(missing.get(uses).getEvent()))
		{
			uses++;
		}
		return findNext(event, missing.subList(uses, missing.size()));
	}

	@Nullable
	private static Step findNext(GameEvent event, List<Step> missing)
	{
		String key = event.getKey();
		if (missing.isEmpty() || event.completes(missing.get(0).getEvent()))
		{
			return missing.isEmpty() ? null : missing.get(0);
		}
		Step second = missing.size() > 1 ? missing.get(1) : null;
		return second != null && key.equals(second.getEvent()) && isEitherOrder(missing.get(0).getEvent(), key) ? second : null;
	}

	/**
	 * Adds the uses that went unnoticed before this step.
	 */
	private void skipUses(Step next)
	{
		for (Step step : getMissing())
		{
			if (step.equals(next) || !isUse(step.getEvent()))
			{
				break;
			}
			splits.add(Split.missed(step.getId(), ticks));
		}
	}

	private static boolean isUse(String key)
	{
		return key.startsWith(GameEvent.Category.INTERACTION + ":");
	}

	/**
	 * The raid decides which of its two Wardens comes first, so the player cannot keep to one order.
	 */
	private static boolean isEitherOrder(String one, String other)
	{
		return !one.equals(other) && WARDENS.matcher(one).replaceAll("Warden").equals(WARDENS.matcher(other).replaceAll("Warden"));
	}

	/**
	 * @return whether the game counts the activity as done, although a step before the last one is missing
	 */
	private boolean isOver(GameEvent event)
	{
		String key = event.getKey();
		List<Step> missing = getMissing();
		return event.getCategory() == GameEvent.Category.KILL_COUNT
			&& key.equals(route.getFinishEvent())
			&& !key.equals(route.getStartEvent())
			&& missing.subList(0, missing.size() - 1).stream().noneMatch(step -> key.equals(step.getEvent()));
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
