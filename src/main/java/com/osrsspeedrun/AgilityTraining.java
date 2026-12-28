package com.osrsspeedrun;

/**
 * Notices the first Agility XP after a break. A lap is only announced at its end, so this is what can start a timer.
 */
class AgilityTraining
{
	// Without XP for this many ticks, the next XP counts as a new start.
	private static final int BREAK = 100;

	private int xp = -1;
	private int lastGainTick;
	private boolean training;

	/**
	 * Forgets the XP, so that the value loaded at login is not taken for a gain.
	 */
	void reset()
	{
		xp = -1;
		training = false;
	}

	/**
	 * @return whether this XP starts a training session
	 */
	boolean update(int newXp, int tick)
	{
		boolean gained = xp >= 0 && newXp > xp;
		xp = newXp;
		if (!gained)
		{
			return false;
		}
		boolean started = !training || tick - lastGainTick > BREAK;
		training = true;
		lastGainTick = tick;
		return started;
	}
}
