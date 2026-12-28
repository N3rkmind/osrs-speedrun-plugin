package com.osrsspeedrun;

import java.awt.Color;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.Constants;

/**
 * Everything needed to draw the timer. It is immutable, so the side panel can read it outside the client thread.
 */
@Value
class SplitsView
{
	static final SplitsView EMPTY = new SplitsView(MoonsRun.Phase.WAITING, 0, 0, List.of(), Color.WHITE, "-",
		DeltaGraph.EMPTY, null, null, TimeFormat.TIME, List.of(), List.of());

	MoonsRun.Phase phase;
	int ticks;
	long tickNanos;
	List<SplitRow> rows;
	Color timerColor;
	String personalBest;
	DeltaGraph graph;
	/** Time gained (negative) or lost in the last segment, in ticks. */
	@Nullable
	Integer previousSegment;
	/** In ticks. */
	@Nullable
	Integer bestPossibleTime;
	TimeFormat format;
	/** The last finished runs, oldest first. */
	List<List<Split>> history;
	/** The splits of the best run, empty if there is none. */
	List<Split> personalBestSplits;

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
