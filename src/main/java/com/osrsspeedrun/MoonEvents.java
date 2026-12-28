package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;

/**
 * Notices what happens in the Moons of Peril, whether or not a run is being timed.
 */
class MoonEvents
{
	private MoonsState previous;
	private Moon lastRoom;

	/**
	 * Forgets what was last seen, so that values loaded at login are not taken for events.
	 */
	void reset()
	{
		previous = null;
		lastRoom = null;
	}

	List<GameEvent> update(MoonsState state)
	{
		List<GameEvent> events = new ArrayList<>();
		Moon room = state.getRoom();
		if (room != null)
		{
			lastRoom = room;
		}

		if (previous != null)
		{
			if (room != null && room != previous.getRoom() && !previous.isInCombat())
			{
				events.add(new GameEvent(GameEvent.Category.START, room.getStep().getDisplayName() + " room entered"));
			}
			if (state.isInCombat() && !previous.isInCombat() && lastRoom != null)
			{
				events.add(new GameEvent(GameEvent.Category.START, lastRoom.getStep().getDisplayName() + " fight started"));
			}
			for (Moon moon : Moon.values())
			{
				if (state.getKills().get(moon) == previous.getKills().get(moon) + 1)
				{
					events.add(new GameEvent(GameEvent.Category.STEP, moon.getStep().getDisplayName() + " defeated"));
				}
			}
		}
		previous = state;
		return events;
	}
}
