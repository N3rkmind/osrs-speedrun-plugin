package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.runelite.api.Constants;

/**
 * A made-up run of the Moons of Peril with made-up records, to show what the settings do when no run is being timed.
 */
class ExampleRun extends Run
{
	private static final Route ROUTE = Route.MOONS;
	private static final List<Split> BEST = splits(198, 402, 609, 634);
	private static final List<Split> FASTER = splits(209, 415, 628, 655);
	private static final List<Split> SLOWER = splits(225, 450, 672, 701);
	private static final List<List<Split>> EARLIER = List.of(splits(205, 408, 612, 640), splits(221, 431, 655, 690), splits(214, 440, 650, 682));
	private static final Records RECORDS = createRecords(ROUTE, EARLIER);

	/** Shortly before the second split, so that one is seen soon. */
	private static final int FROM = 394;
	private static final int SHOWN_TICKS = 100;

	/** The most splits a picture has room for. */
	private static final int PICTURED = 4;

	private final Route route;
	private final Records records;
	private final Set<String> gold;

	private ExampleRun(List<Split> run, int ticks)
	{
		this(ROUTE, RECORDS, run, ticks, run == BEST);
	}

	private ExampleRun(Route route, Records records, List<Split> run, int ticks, boolean best)
	{
		this.route = route;
		this.records = records;
		this.ticks = ticks;
		// The first split of the best run is faster than ever.
		gold = best ? Set.of(run.get(0).getStep()) : Set.of();
		run.stream().filter(split -> split.getTicks() <= ticks).forEach(splits::add);
		phase = splits.size() == run.size() ? Phase.FINISHED : Phase.RUNNING;
	}

	/**
	 * @return what the splits of the speedrun in view are called, or its groups if it has too many
	 */
	static List<String> getNames(SplitsView view)
	{
		return view.getGroups().isEmpty() ? view.getRows().stream().map(SplitRow::getName).collect(Collectors.toList())
			: view.getGroups().stream().map(SplitGroup::getName).collect(Collectors.toList());
	}

	/**
	 * Makes a picture of a speedrun with made-up times. Its time stands still.
	 *
	 * @param names what its splits are called. Without any this is the Moons of Peril.
	 */
	static SplitsView still(String title, List<String> names, SplitsView settings)
	{
		Route pictured = ROUTE;
		if (!names.isEmpty())
		{
			List<String> shown = new ArrayList<>(names.subList(0, Math.min(names.size(), PICTURED)));
			if (names.size() > PICTURED)
			{
				shown.set(PICTURED - 1, "...");
			}
			pictured = new Route("example", title, "", null, IntStream.range(0, shown.size())
				.mapToObj(i -> new Step("example" + i, shown.get(i), null)).collect(Collectors.toList()), null);
		}
		int count = pictured.getSteps().size();
		List<List<Split>> earlier = new ArrayList<>();
		for (List<Split> run : EARLIER)
		{
			earlier.add(rename(run, pictured));
		}
		// In the second split if there is one.
		return new ExampleRun(pictured, createRecords(pictured, earlier), rename(BEST, pictured), count == 1 ? FROM / 3 : FROM, true)
			.createView(System.nanoTime() - TimeUnit.SECONDS.toNanos(1), settings);
	}

	private static List<Split> rename(List<Split> run, Route route)
	{
		return IntStream.range(0, route.getSteps().size())
			.mapToObj(i -> new Split(route.getSteps().get(i).getId(), run.get(i).getTicks()))
			.collect(Collectors.toList());
	}

	private static List<Split> splits(int... ticks)
	{
		return IntStream.range(0, ticks.length)
			.mapToObj(i -> new Split(ROUTE.getSteps().get(i).getId(), ticks[i]))
			.collect(Collectors.toList());
	}

	private static Records createRecords(Route route, List<List<Split>> earlier)
	{
		Records records = new Records();
		for (List<Split> run : earlier)
		{
			for (int i = 0; i < run.size(); i++)
			{
				records.addSegment(run, i, getKeys(route).get(i));
			}
			records.addRun(run, Records.MAX_HISTORY);
		}
		return records;
	}

	private static List<String> getKeys(Route route)
	{
		return IntStream.range(0, route.getSteps().size())
			.mapToObj(i -> Records.segmentKey(i, route.getSteps().get(i).getId()))
			.collect(Collectors.toList());
	}

	/**
	 * @param nanos how long the example has been shown. It starts over after a while.
	 * @param settings a view with the look and the settings of the plugin to use
	 */
	static SplitsView running(long nanos, SplitsView settings)
	{
		long tickNanos = Constants.GAME_TICK_LENGTH * 1_000_000L;
		return new ExampleRun(BEST, FROM + (int) (nanos / tickNanos % SHOWN_TICKS)).createView(System.nanoTime() - nanos % tickNanos, settings);
	}

	private static List<Split> getRun(Outcome outcome)
	{
		return outcome == Outcome.BEST ? BEST : outcome == Outcome.FASTER ? FASTER : SLOWER;
	}

	static SplitsView finished(Outcome outcome, SplitsView settings)
	{
		List<Split> run = getRun(outcome);
		return new ExampleRun(run, last(run)).createView(0, settings).withTimerColor(outcome.getColor());
	}

	/**
	 * @param nanos when it finished, see {@link System#nanoTime}
	 */
	static Finish finish(Outcome outcome, long nanos, SplitsView settings)
	{
		int delta = last(getRun(outcome)) - last(RECORDS.getPersonalBest());
		return new Finish(nanos, outcome, true, settings.getPluginOptions().getTimeFormat().delta(delta) + " vs personal best");
	}

	private static int last(List<Split> splits)
	{
		return splits.isEmpty() ? 0 : splits.get(splits.size() - 1).getTicks();
	}

	private SplitsView createView(long tickNanos, SplitsView settings)
	{
		RouteOptions options = settings.getPluginOptions();
		TimeFormat format = options.getTimeFormat();
		ComparisonSource source = options.getComparison();
		List<Split> comparison = records.getComparison(source, EARLIER.size(), new Rooms(route));
		List<Split> done = List.copyOf(getSplits());
		DeltaGraph graph = DeltaGraph.build(this, comparison, gold);
		return new SplitsView(route, List.of(route), Map.of(), null, null, null, false, null, phase, ticks, tickNanos,
			SplitRows.build(this, route, comparison, gold, format, options.getSplitTimes(), List.of()), List.of(),
			done, comparison, source.getShortName(), source == ComparisonSource.PERSONAL_BEST ? SplitsPainter.GOLD : SplitsPainter.AVERAGE,
			settings.getLook(), last(done), SplitRows.currentSegment(this, comparison),
			graph.getLatestDelta() <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND, format.ticks(last(records.getPersonalBest())),
			graph, SplitRows.previousSegment(this, comparison),
			records.getBestPossibleTime(done, ticks, getKeys(route).subList(done.size(), route.getSteps().size())), records.getSumOfBest(getKeys(route)),
			format, records.getHistory(EARLIER.size()), records.getPersonalBest(), true, RouteOptions.DEFAULT, options, List.of());
	}
}
