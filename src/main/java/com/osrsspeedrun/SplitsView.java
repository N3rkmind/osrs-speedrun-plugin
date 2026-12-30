package com.osrsspeedrun;

import java.awt.Color;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;
import net.runelite.api.Constants;

/**
 * Everything needed to draw the timer. It is immutable, so the side panel can read it outside the client thread.
 */
@Value
class SplitsView
{
	static final SplitsView EMPTY = new SplitsView(Route.MOONS, List.of(Route.MOONS), Map.of(), null, null, null, false, null, Run.Phase.WAITING, 0, 0, List.of(), List.of(), List.of(), List.of(), "", Color.WHITE, Look.CLASSIC, 0, null, Color.WHITE, "-",
		DeltaGraph.EMPTY, null, null, null, TimeFormat.TIME, List.of(), List.of(), true, RouteOptions.DEFAULT,
		new RouteOptions(TimeFormat.TIME, SplitTimes.TOTAL, ComparisonSource.PERSONAL_BEST, Look.CLASSIC, 5), List.of());

	Route route;
	/** Every route that can be chosen. */
	List<Route> routes;
	/** The best time of each route that has one, as text, by the id of the route. */
	Map<String, String> personalBests;
	/** The list a speedrun is being made or edited with, or null if none is. */
	@Nullable
	Recording.View recording;
	/** The raid mode this route is for, or null if any. */
	@Nullable
	RaidMode mode;
	/** What is wrong with the run in progress, or null. */
	@Nullable
	String warning;
	/** Whether another route has the same start, so that the name has to say which one is timed. */
	boolean startShared;
	/** The raid mode the events of this route already decide, or null. */
	@Nullable
	RaidMode fixedMode;
	Run.Phase phase;
	int ticks;
	long tickNanos;
	List<SplitRow> rows;
	/** What to list instead of the rows, or nothing if there are few enough of them. */
	List<SplitGroup> groups;
	List<Split> splits;
	/** The splits of the run this one is compared with, empty if there is none. */
	List<Split> comparison;
	String comparisonName;
	Color comparisonColor;
	@With
	Look look;
	/** When the current split began, in ticks since the start of the run. */
	int splitStart;
	/** How long the current split took in the comparison, in ticks. */
	@Nullable
	Integer comparisonSegment;
	@With
	Color timerColor;
	String personalBest;
	DeltaGraph graph;
	/** Time gained (negative) or lost in the last segment, in ticks. */
	@Nullable
	Integer previousSegment;
	/** In ticks. */
	@Nullable
	Integer bestPossibleTime;
	/** The time of a run made of the fastest segments, in ticks. */
	@Nullable
	Integer sumOfBest;
	TimeFormat format;
	/** The last finished runs, oldest first. */
	List<List<Split>> history;
	/** The splits of the best run, empty if there is none. */
	List<Split> personalBestSplits;
	/** Whether the side panel opens the split being done by itself. */
	boolean openCurrentSplit;
	/** What the player chose for this route only. */
	RouteOptions options;
	/** The settings of the plugin, for what was not chosen. */
	@With
	RouteOptions pluginOptions;
	/** The times of earlier versions of the route, oldest first. */
	@With
	List<Records.Outdated> outdated;

	/**
	 * The time to display. Between two game ticks it follows the real clock, so that it moves smoothly.
	 */
	long getElapsedMillis()
	{
		long millis = (long) ticks * Constants.GAME_TICK_LENGTH;
		if (phase == Run.Phase.RUNNING)
		{
			millis += Math.min((System.nanoTime() - tickNanos) / 1_000_000, Constants.GAME_TICK_LENGTH - 1);
		}
		return millis;
	}
}
