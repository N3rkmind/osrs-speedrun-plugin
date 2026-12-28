package com.osrsspeedrun;

import java.util.Objects;

/**
 * Notices the player's first hit in each boss fight.
 */
class BossFights
{
	// Without a hit for this many ticks, the next one counts as a new fight.
	private static final int FIGHT_TIMEOUT = 100;

	private String boss;
	private int lastHitTick;

	void reset()
	{
		boss = null;
	}

	/**
	 * @return whether this hit starts a fight
	 */
	boolean hit(String name, int tick)
	{
		boolean started = !name.equals(boss) || tick - lastHitTick > FIGHT_TIMEOUT;
		boss = name;
		lastHitTick = tick;
		return started;
	}

	void died(String name)
	{
		if (Objects.equals(name, boss))
		{
			reset();
		}
	}
}
