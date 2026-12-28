package com.osrsspeedrun;

/**
 * Tells impatient clicks on the same thing apart from a new use of it.
 */
class Clicks
{
	// The same click again within this many ticks of the last one is not new.
	private static final int REPEAT = 10;

	private String last;
	private int lastTick;

	/**
	 * @param target identifies what was clicked, so that two obstacles with the same name are not mixed up
	 * @return whether this is a new use
	 */
	boolean click(String target, int tick)
	{
		boolean repeated = target.equals(last) && tick - lastTick <= REPEAT;
		last = target;
		lastTick = tick;
		return !repeated;
	}

	void reset()
	{
		last = null;
	}
}
