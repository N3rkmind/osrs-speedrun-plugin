package com.osrsspeedrun;

/**
 * Follows one run of a custom route. Its steps must happen in order, and any other event is ignored.
 * If a lap starts at the end of another, the end of one is also the start of the next.
 */
class CustomRun extends Run
{
	private final Route route;
	private final boolean lap;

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
				// Before the first split, the same start again means a new attempt.
				if (!splits.isEmpty())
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
		phase = Phase.RUNNING;
	}
}
