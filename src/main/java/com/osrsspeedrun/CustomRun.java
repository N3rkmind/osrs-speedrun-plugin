package com.osrsspeedrun;

/**
 * Follows one run of a custom route. Its steps must happen in order, and any other event is ignored.
 * In laps, the end of one is the start of the next, so that no time is lost between them.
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

	/**
	 * @param age how many ticks ago the event began, if it starts the run
	 */
	Event update(GameEvent event, int age)
	{
		String key = event.getKey();
		boolean lapEnd = lap && key.equals(route.getFinishEvent());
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
			// Before the first split, the same start again means a new attempt. A lap that ends early missed a step.
			if (!splits.isEmpty() && !lap)
			{
				return Event.NONE;
			}
		}

		if (!key.equals(route.getStartEvent()) && !lapEnd)
		{
			return Event.NONE;
		}
		start(lapEnd ? 0 : age);
		return Event.STARTED;
	}

	/**
	 * Starts the next lap at the end of this one.
	 *
	 * @return whether this route is a lap
	 */
	boolean startNextLap()
	{
		if (lap)
		{
			start(0);
		}
		return lap;
	}

	boolean isLap()
	{
		return lap;
	}

	private void start(int age)
	{
		reset();
		ticks = age;
		phase = Phase.RUNNING;
	}
}
