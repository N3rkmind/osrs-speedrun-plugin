package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;

/**
 * Notices each defeated Moon, whether or not a run is being timed.
 */
class MoonKills
{
	private MoonsState previous;

	/**
	 * Forgets what was last seen, so that values loaded at login are not taken for kills.
	 */
	void reset()
	{
		previous = null;
	}

	List<Moon> update(MoonsState state)
	{
		List<Moon> killed = new ArrayList<>();
		if (previous != null)
		{
			for (Moon moon : Moon.values())
			{
				if (state.getKills().get(moon) == previous.getKills().get(moon) + 1)
				{
					killed.add(moon);
				}
			}
		}
		previous = state;
		return killed;
	}
}
