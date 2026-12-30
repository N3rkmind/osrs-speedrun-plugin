package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;

/**
 * What is kept about a custom speedrun besides its splits. It is saved apart from the route, because earlier versions of
 * the plugin would drop it when they save theirs. Saved as JSON, so renaming a field loses it.
 */
@Value
@With
class RouteDetails
{
	static final RouteDetails EMPTY = new RouteDetails(List.of(), null);

	/** Everything that happened when the speedrun was made, or nothing if it was made by an earlier version. */
	List<RecordedEvent> events;
	/** The raid mode the player chose for it, or null. */
	@Nullable
	RaidMode mode;

	/**
	 * @return these details without what cannot be used after reading them from the config
	 */
	RouteDetails repair()
	{
		List<RecordedEvent> usable = events == null ? List.of()
			: events.stream().filter(line -> line != null && line.isValid()).collect(Collectors.toList());
		return new RouteDetails(usable, mode);
	}

	/**
	 * @return the lines to edit the route with. Without its recording those are only the events it is made of.
	 */
	List<RecordedEvent> getLines(Route route)
	{
		// An earlier version of the plugin may have changed the route since.
		if (!events.isEmpty() && keys(getKept(events)).equals(keys(route.getEvents())))
		{
			return events;
		}
		return route.getEvents().stream()
			.map(event -> new RecordedEvent(0, event, null, 1, null, null, true, null))
			.collect(Collectors.toList());
	}

	/**
	 * @return what the player calls each split of the route in its usual order, null for those they did not name
	 */
	List<String> getSplitNames(Route route)
	{
		return getLines(route).stream()
			.filter(RecordedEvent::isKept)
			.skip(1)
			.map(RecordedEvent::getSplitName)
			.collect(Collectors.toList());
	}

	static List<GameEvent> getKept(List<RecordedEvent> lines)
	{
		return lines.stream().filter(RecordedEvent::isKept).map(RecordedEvent::getEvent).collect(Collectors.toList());
	}

	static List<String> keys(List<GameEvent> events)
	{
		return events.stream().map(GameEvent::getKey).collect(Collectors.toList());
	}

	/**
	 * @return the splits of the run the speedrun was made from, or null if not all of its times are known
	 */
	@Nullable
	List<Split> getRecordedRun(Route route)
	{
		if (route.hasOtherStarts())
		{
			// These are timed from when the start began, and only its end was recorded.
			return null;
		}
		List<RecordedEvent> kept = events.stream().filter(RecordedEvent::isKept).collect(Collectors.toList());
		if (kept.size() != route.getSteps().size() + 1 || kept.stream().anyMatch(line -> line.getTick() == null))
		{
			return null;
		}
		List<Split> splits = new ArrayList<>();
		int start = kept.get(0).getTick();
		int last = 0;
		for (int i = 1; i < kept.size(); i++)
		{
			int ticks = kept.get(i).getTick() - start;
			if (ticks < last)
			{
				return null;
			}
			Split split = new Split(route.getSteps().get(i - 1).getId(), ticks);
			Integer death = findDeath(kept.get(i - 1), kept.get(i));
			splits.add(death == null ? split : split.withTicks(death - start).asKill(ticks));
			last = ticks;
		}
		return last == 0 ? null : splits;
	}

	/**
	 * @return when the boss died that was fought between these two events, or null if they are not a boss fight
	 */
	@Nullable
	private Integer findDeath(RecordedEvent before, RecordedEvent after)
	{
		String fight = before.getEvent().getKey();
		if (!SplitNames.isBossFight(fight, after.getEvent().getKey()))
		{
			return null;
		}
		return events.subList(events.indexOf(before), events.indexOf(after)).stream()
			.filter(line -> line.getTick() != null && SplitNames.isDeath(line.getEvent(), fight))
			.map(RecordedEvent::getTick)
			.findFirst()
			.orElse(null);
	}
}
