package com.osrsspeedrun;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/**
 * The paths of the Tombs of Amascut in a custom route. The player does them in any order, so each path moves as one part of
 * the route, with everything up to the next path. A route without at least two of them keeps its fixed order.
 *
 * An order is a list of positions in the events of the route, where 0 is the event that usually starts it. A run started in
 * another path has that usual start later on. It has no step of its own then, so its split uses the one of the event that
 * started the run instead.
 */
class Rooms
{
	private static final Pattern PATH = Pattern.compile("^" + GameEvent.Category.INTERACTION + ":.* Path of (?<name>.+)$");
	/** What only comes after the paths. */
	private static final List<String> AFTER = List.of("Osmumten", "Warden", " Entry");

	private final Route route;
	private final List<String> keys = new ArrayList<>();
	/** The positions at which each path starts, or nothing if the order is fixed. */
	private final List<Integer> entrances = new ArrayList<>();
	/** The position of the first event after the paths. */
	private int end;

	Rooms(Route route)
	{
		this.route = route;
		if (!route.isCustom())
		{
			return;
		}
		keys.add(route.getStartEvent());
		route.getSteps().forEach(step -> keys.add(step.getEvent()));

		List<String> names = new ArrayList<>();
		for (int i = 0; i < keys.size(); i++)
		{
			Matcher matcher = PATH.matcher(keys.get(i));
			if (matcher.matches())
			{
				entrances.add(i);
				names.add(matcher.group("name"));
			}
		}
		end = entrances.isEmpty() ? 0 : entrances.get(entrances.size() - 1) + 1;
		while (end < keys.size() && !isAfter(keys.get(end)))
		{
			end++;
		}
		// The time of the last path is only known if something comes after it.
		if (names.size() < 2 || names.stream().distinct().count() < names.size() || end == keys.size())
		{
			entrances.clear();
		}
	}

	private static boolean isAfter(String key)
	{
		return key.startsWith(GameEvent.Category.KILL_COUNT + ":") || AFTER.stream().anyMatch(key::contains);
	}

	boolean isFlexible()
	{
		return !entrances.isEmpty();
	}

	boolean isEntrance(int position)
	{
		return entrances.contains(position);
	}

	/**
	 * @return the keys of the events that can start the route, or nothing if it is no custom one
	 */
	List<String> getStarts()
	{
		Stream<String> starts = startPositions().stream().map(keys::get);
		return (route.hasOtherStarts() ? Stream.concat(starts, route.getOtherStarts().stream()) : starts).collect(Collectors.toList());
	}

	private List<Integer> startPositions()
	{
		if (keys.isEmpty())
		{
			return List.of();
		}
		return isEntrance(0) ? entrances : List.of(0);
	}

	/**
	 * @return the position of the event that this one starts the route with, or -1 if it does not start it
	 */
	int findStart(GameEvent event)
	{
		return startPositions().stream().filter(position -> event.completes(keys.get(position))).findFirst()
			.orElse(route.hasOtherStarts() && route.getOtherStarts().stream().anyMatch(event::isStart) ? 0 : -1);
	}

	String getKey(int position)
	{
		return keys.get(position);
	}

	List<Integer> getUsualOrder()
	{
		return Stream.iterate(0, i -> i + 1).limit(keys.size()).collect(Collectors.toList());
	}

	/**
	 * Moves the path that starts at one position in the order to another one before it.
	 */
	List<Integer> move(List<Integer> order, int from, int to)
	{
		List<Integer> moved = new ArrayList<>(order);
		int start = order.get(from);
		int next = entrances.indexOf(start) + 1;
		int size = (next < entrances.size() ? entrances.get(next) : end) - start;
		Collections.rotate(moved.subList(to, from + size), size);
		return moved;
	}

	/**
	 * @return the order with the path that starts with this event first
	 */
	List<Integer> startWith(List<Integer> order, int start)
	{
		return order.get(0) == start ? order : move(order, order.indexOf(start), 0);
	}

	/**
	 * @return the step at a place in the order. The first place has none.
	 */
	Step getStep(List<Integer> order, int place)
	{
		int position = order.get(place);
		return position == 0 ? route.getStep(Split.start(getStepId(order, place), 0)) : route.getSteps().get(position - 1);
	}

	private String getStepId(List<Integer> order, int place)
	{
		int position = order.get(place);
		return route.getSteps().get((position == 0 ? order.get(0) : position) - 1).getId();
	}

	private Split createSplit(List<Integer> order, int place, int ticks)
	{
		String id = getStepId(order, place);
		return order.get(place) == 0 ? Split.start(id, ticks) : new Split(id, ticks);
	}

	/**
	 * @return the split of the event at a place in the order
	 */
	Split createSplit(List<Integer> order, int place, int ticks, boolean missed)
	{
		Split split = createSplit(order, place, ticks);
		return missed ? split.asMissed() : split;
	}

	/**
	 * @return the order of a finished run, or null if it has not all steps
	 */
	@Nullable
	List<Integer> getOrder(List<Split> run)
	{
		if (run.size() != keys.size() - 1)
		{
			return null;
		}
		List<Integer> order = new ArrayList<>();
		order.add(0);
		for (Split split : run)
		{
			int position = route.getSteps().indexOf(route.getStep(split.getStep())) + 1;
			if (split.isStart())
			{
				order.set(0, position);
				position = 0;
			}
			order.add(position);
		}
		int entrance = isFlexible() ? findEntrance(order.get(1)) : 0;
		if (isEntrance(0) && order.get(0) == 0 && entrance > 0 && entrance != order.get(1))
		{
			// An earlier version of the plugin saved this run again, without what it does not know.
			order.set(order.indexOf(entrance), 0);
			order.set(0, entrance);
		}
		return order;
	}

	/**
	 * @return where the path that this position is part of starts, or 0 if it is part of none
	 */
	private int findEntrance(int position)
	{
		return position >= end ? 0 : entrances.stream().filter(entrance -> entrance <= position).reduce(0, Math::max);
	}

	/**
	 * Tells which split of the usual order a segment is, where 0 is the first one. A part of a path stays the same one
	 * whenever the path is done, although another event may end it.
	 *
	 * @param place the place in the order of the event that ends the segment
	 */
	int getSegment(List<Integer> order, int place)
	{
		int before = order.get(place - 1);
		return isFlexible() && before < end ? before : place - 1;
	}

	/**
	 * Tells which record a segment belongs to. Each part of a path has its own, whenever the path is done.
	 *
	 * @param place the place in the order of the event that ends the segment
	 * @param kill whether it ended with the death of a boss
	 * @param afterKill whether the one before did, so that this one has the way from there in it
	 */
	String getSegmentKey(List<Integer> order, int place, boolean kill, boolean afterKill)
	{
		int before = order.get(place - 1);
		// A part of a path lasts until what usually follows it, even if another path follows this time.
		String key = isFlexible() && before < end ? Records.segmentKey(before, route.getSteps().get(before).getId())
			: Records.segmentKey(place - 1, getStepId(order, place));
		// Times with and without the way between two rooms cannot be compared.
		return key + (kill ? ":kill" : "") + (afterKill ? ":way" : "");
	}

	/**
	 * @return whether the segment that ends at this place is a boss fight, which is over when the boss dies
	 */
	boolean isBossFight(List<Integer> order, int place)
	{
		return place < order.size() && SplitNames.isBossFight(keys.get(order.get(place - 1)), keys.get(order.get(place)));
	}

	/**
	 * Puts the paths, or the Moons of Peril, of a finished run in the order of another one.
	 */
	List<Split> arrangeLike(List<Split> run, List<Split> other)
	{
		if (!route.isCustom())
		{
			return MoonsRun.arrange(run, other.stream().map(Split::getStep).collect(Collectors.toList()));
		}
		List<Integer> order = isFlexible() ? getOrder(other) : null;
		return order == null ? run : arrange(run, order);
	}

	/**
	 * Puts the paths of a finished run in another order. Each part keeps its duration, so the total stays the same.
	 * The ways between two rooms stay where they are, so the first path has none in either order.
	 */
	List<Split> arrange(List<Split> run, List<Integer> order)
	{
		List<Integer> old = isFlexible() ? getOrder(run) : null;
		if (old == null || old.subList(0, end).equals(order.subList(0, end)))
		{
			return run;
		}
		// How long each part of a path lasted, by the position of the event that starts it.
		int[] durations = new int[end];
		// The parts whose durations are only known together, because the event between them was missed.
		List<List<Integer>> joined = new ArrayList<>();
		// The parts that ended with the death of a boss, and how long the ways after them were.
		Set<Integer> kills = new HashSet<>();
		Deque<Integer> ways = new ArrayDeque<>();
		for (int place = 1; place <= end; place++)
		{
			int before = old.get(place - 1);
			Split split = run.get(place - 1);
			durations[before] = split.getTicks() - (place == 1 ? 0 : run.get(place - 2).getNextStart());
			if (split.isKill())
			{
				kills.add(before);
				ways.add(split.getLeft() - split.getTicks());
			}
			if (split.isMissed())
			{
				boolean longer = place > 1 && run.get(place - 2).isMissed();
				if (!longer)
				{
					joined.add(new ArrayList<>(List.of(before)));
				}
				joined.get(joined.size() - 1).add(old.get(place));
			}
		}

		List<Split> arranged = new ArrayList<>();
		int ticks = 0;
		for (int place = 1; place <= end; place++)
		{
			int before = order.get(place - 1);
			ticks += durations[before];
			List<Integer> done = order.subList(0, place);
			boolean known = joined.stream().allMatch(parts -> done.containsAll(parts) || Collections.disjoint(done, parts));
			Split split = createSplit(order, place, ticks, !known);
			if (kills.contains(before))
			{
				ticks += ways.remove();
				split = split.asKill(ticks);
			}
			arranged.add(split);
		}
		// What follows the paths is the same in both.
		arranged.addAll(run.subList(end, run.size()));
		return arranged;
	}
}
