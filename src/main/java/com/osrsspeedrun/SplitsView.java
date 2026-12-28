package com.osrsspeedrun;

import java.awt.Color;
import java.util.List;
import lombok.Value;
import net.runelite.api.Constants;

/**
 * Everything needed to draw the timer. It is immutable, so the side panel can read it outside the client thread.
 */
@Value
class SplitsView
{
	static final SplitsView EMPTY = new SplitsView(MoonsRun.Phase.WAITING, 0, 0, List.of(), Color.WHITE, "-");

	MoonsRun.Phase phase;
	int ticks;
	long tickNanos;
	List<SplitRow> rows;
	Color timerColor;
	String personalBest;

	/**
	 * The time to display. Between two game ticks it follows the real clock, so that it moves smoothly.
	 */
	long getElapsedMillis()
	{
		long millis = (long) ticks * Constants.GAME_TICK_LENGTH;
		if (phase == MoonsRun.Phase.RUNNING)
		{
			millis += Math.min((System.nanoTime() - tickNanos) / 1_000_000, Constants.GAME_TICK_LENGTH - 1);
		}
		return millis;
	}
}
