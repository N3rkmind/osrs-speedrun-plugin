package com.osrsspeedrun;

import lombok.RequiredArgsConstructor;

/**
 * Follows one run of a custom route. Its steps must happen in order, and any other event is ignored.
 */
@RequiredArgsConstructor
class CustomRun extends Run
{
	private final Route route;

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
			if (!splits.isEmpty())
			{
				return Event.NONE;
			}
			// Before the first split, the same start again means a new attempt.
		}

		if (!key.equals(route.getStartEvent()))
		{
			return Event.NONE;
		}
		reset();
		phase = Phase.RUNNING;
		return Event.STARTED;
	}
}
