package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Value;

/**
 * Follows one run of a custom route. Its steps must happen in order, and any other event is ignored.
 * Only the paths of the Tombs of Amascut and its two Wardens can come in another order.
 * If a lap starts at the end of another, the end of one is also the start of the next.
 */
class CustomRun extends Run
{
	private static final Pattern WARDENS = Pattern.compile("(?:Elidinis'|Tumeken's) Warden");

	private final Route route;
	private final boolean lap;
	@Getter
	private final Rooms rooms;
	/** The order in which the events are expected, starting with the one that starts the run. See {@link Rooms}. */
	@Getter
	private List<Integer> order;
	/** Everything that happened since the start, also what is no split. */
	@Getter
	private final List<Past> past = new ArrayList<>();
	/** Whether the player only attacked since the start. */
	private boolean onlyAttacks;
	/** Whether the game announced the room this run started in. */
	private boolean announced;
	/** Whether that announcement started the run, because the use that led to the room went unnoticed. */
	private boolean useMissed;
	/** Whether a boss just died, and the player has not entered the next room yet. */
	private boolean leaving;
	/** The use that started this run as it began, until it is over. */
	@Nullable
	private String begun;

	/** Something that happened this many ticks after the start. */
	@Value
	static class Past
	{
		int ticks;
		GameEvent event;
	}

	CustomRun(Route route)
	{
		this.route = route;
		lap = route.isLap();
		rooms = new Rooms(route);
		order = rooms.getUsualOrder();
	}

	/**
	 * Counts a game tick. The events of that tick come after it.
	 */
	void tick()
	{
		if (phase == Phase.RUNNING)
		{
			ticks++;
		}
	}

	/**
	 * Starts the run as soon as the player begins to use something, if the route has several starts. A use only counts once
	 * it is over, which can be long after the player went on. Other routes keep to that, as their times were made with it.
	 */
	Event begin(GameEvent event)
	{
		if (!route.hasOtherStarts() || phase == Phase.RUNNING || rooms.findStart(event) < 0)
		{
			return Event.NONE;
		}
		begun = null;
		Event result = update(event);
		begun = event.getKey();
		return result;
	}

	Event update(GameEvent event)
	{
		if (begun != null && isUse(event.getKey()))
		{
			boolean over = event.getKey().equals(begun);
			begun = null;
			if (over)
			{
				return Event.NONE;
			}
		}
		Event result = advance(event);
		if (phase != Phase.WAITING)
		{
			past.add(new Past(ticks, event));
			onlyAttacks &= event.isAttack();
		}
		return result;
	}

	/**
	 * @return whether the event that started this run also starts the other route
	 */
	boolean canGoOnAs(Route other)
	{
		return !past.isEmpty() && new CustomRun(other).update(past.get(0).getEvent()) == Event.STARTED;
	}

	/**
	 * Goes through what happened in a run of another route with the same start, as if it had been one of this route.
	 *
	 * @param onEvent called with what each event does in this run
	 */
	void replay(List<Past> events, int until, Consumer<Event> onEvent)
	{
		for (Past each : events)
		{
			advanceTo(each.getTicks());
			onEvent.accept(update(each.getEvent()));
		}
		advanceTo(until);
	}

	private void advanceTo(int until)
	{
		while (phase == Phase.RUNNING && ticks < until)
		{
			tick();
		}
	}

	private Event advance(GameEvent event)
	{
		String key = event.getKey();
		if (phase == Phase.RUNNING)
		{
			if (leaving && enter(event))
			{
				return Event.NONE;
			}
			int next = splits.size() + 1;
			if (rooms.isBossFight(order, next) && SplitNames.isDeath(event, rooms.getKey(order.get(next - 1))))
			{
				// Which room comes next is only known once the player enters it.
				splits.add(rooms.createSplit(order, next, ticks, false).asKill(ticks));
				leaving = true;
				return Event.SPLIT;
			}
			List<Integer> found = findOrder(event, order, next);
			if (found != null)
			{
				order = found;
				// What was expected before this went unnoticed.
				while (!event.completes(rooms.getKey(order.get(splits.size() + 1))))
				{
					splits.add(rooms.createSplit(order, splits.size() + 1, ticks, true));
				}
				splits.add(rooms.createSplit(order, splits.size() + 1, ticks, false));
				if (splits.size() < route.getSteps().size())
				{
					return Event.SPLIT;
				}
				phase = Phase.FINISHED;
				return Event.FINISHED;
			}
			if (!lap)
			{
				if (isOver(event))
				{
					phase = Phase.FINISHED;
					return Event.INCOMPLETE;
				}
				// Before the first split, the same start again means a new attempt. More attacks are still the same fight.
				if (!splits.isEmpty() || onlyAttacks && event.isAttack())
				{
					return Event.NONE;
				}
			}
			else if (key.equals(route.getFinishEvent()) && !isChained())
			{
				// The lap ended without one of its steps, so it cannot be compared.
				reset();
				return Event.CANCELLED;
			}
			else if (route.getSteps().stream().anyMatch(step -> key.equals(step.getEvent())) && !key.equals(route.getFinishEvent()))
			{
				return Event.NONE;
			}
			if (route.hasOtherStarts())
			{
				// What can start this run also happens during it, so it is no new attempt.
				return Event.NONE;
			}
		}

		int position = rooms.findStart(event);
		if (position < 0)
		{
			return Event.NONE;
		}
		boolean announcement = !key.equals(rooms.getKey(position)) && !isUse(key);
		boolean again = phase == Phase.RUNNING && position == order.get(0);
		if (again && announcement && !announced)
		{
			// The use that led here already started the run, as the player entered.
			announced = true;
			return Event.NONE;
		}
		if (again && !announcement && useMissed)
		{
			// Only noticed after the announcement it led to.
			return Event.NONE;
		}
		start();
		order = rooms.startWith(order, position);
		announced = announcement;
		useMissed = announcement;
		return Event.STARTED;
	}

	/**
	 * Notes which room the player enters after the death of a boss, if this event says so.
	 *
	 * @return whether that is all this event means
	 */
	private boolean enter(GameEvent event)
	{
		int place = splits.size();
		List<Integer> found = findOrder(event, order, place);
		if (found == null)
		{
			return false;
		}
		leaving = false;
		order = found;
		// If the entrance went unnoticed, this event is already the next split.
		boolean entrance = event.completes(rooms.getKey(order.get(place)));
		int death = splits.get(place - 1).getTicks();
		splits.set(place - 1, rooms.createSplit(order, place, death, false).asKill(entrance ? ticks : death));
		return entrance;
	}

	/**
	 * Expects the paths that are left in the order of the run this one is compared with.
	 */
	void expect(List<Split> comparison)
	{
		List<Integer> usual = rooms.isFlexible() ? rooms.getOrder(comparison) : null;
		if (usual != null && splits.isEmpty())
		{
			order = phase == Phase.WAITING ? usual : rooms.startWith(usual, order.get(0));
		}
	}

	/**
	 * @return the key of the event that started this run, or is expected to
	 */
	String getStartKey()
	{
		return rooms.getKey(order.get(0));
	}

	/**
	 * @return the steps that did not happen yet, in the order they are expected
	 */
	List<Step> getMissing()
	{
		List<Step> missing = new ArrayList<>();
		for (int place = splits.size() + 1; place < order.size(); place++)
		{
			missing.add(rooms.getStep(order, place));
		}
		return missing;
	}

	/**
	 * Finds an order in which this event is what comes next, or comes after uses that went unnoticed.
	 *
	 * @param place the first place in the order that is still open
	 * @return the order, or null if it is not the turn of this event
	 */
	@Nullable
	private List<Integer> findOrder(GameEvent event, List<Integer> order, int place)
	{
		if (place >= order.size())
		{
			return null;
		}
		List<List<Integer>> orders = new ArrayList<>();
		orders.add(order);
		if (rooms.isEntrance(order.get(place)))
		{
			for (int from = place + 1; from < order.size(); from++)
			{
				if (rooms.isEntrance(order.get(from)))
				{
					orders.add(rooms.move(order, from, place));
				}
			}
		}
		for (List<Integer> each : orders)
		{
			String expected = rooms.getKey(each.get(place));
			if (event.completes(expected))
			{
				return each;
			}
			if (place + 1 < each.size() && event.getKey().equals(rooms.getKey(each.get(place + 1))) && isEitherOrder(expected, event.getKey()))
			{
				List<Integer> swapped = new ArrayList<>(each);
				Collections.swap(swapped, place, place + 1);
				return swapped;
			}
		}
		if (lap || isUse(event.getKey()))
		{
			return null;
		}
		// The use of something can go unnoticed. What the game announces after it shows that the run went on.
		return orders.stream()
			.filter(each -> isUse(rooms.getKey(each.get(place))))
			.map(each -> findOrder(event, each, place + 1))
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null);
	}

	private static boolean isUse(String key)
	{
		return key.startsWith(GameEvent.Category.INTERACTION + ":");
	}

	/**
	 * The raid decides which of its two Wardens comes first, so the player cannot keep to one order.
	 */
	private static boolean isEitherOrder(String one, String other)
	{
		return !one.equals(other) && WARDENS.matcher(one).replaceAll("Warden").equals(WARDENS.matcher(other).replaceAll("Warden"));
	}

	/**
	 * @return whether the game counts the activity as done, although a step before the last one is missing
	 */
	private boolean isOver(GameEvent event)
	{
		String key = event.getKey();
		List<Step> missing = getMissing();
		return event.getCategory() == GameEvent.Category.KILL_COUNT
			&& key.equals(route.getFinishEvent())
			&& rooms.findStart(event) < 0
			&& missing.subList(0, missing.size() - 1).stream().noneMatch(step -> key.equals(step.getEvent()));
	}

	private boolean isChained()
	{
		return lap && route.getStartEvent().equals(route.getFinishEvent());
	}

	/**
	 * Starts the next lap at the end of this one, if that is where it starts.
	 *
	 * @return whether the next lap started
	 */
	boolean startNextLap()
	{
		if (isChained())
		{
			start();
		}
		return isChained();
	}

	boolean isLap()
	{
		return lap;
	}

	/**
	 * @return the keys of the records of all segments, in the order of this run
	 */
	List<String> getSegmentKeys()
	{
		List<String> keys = new ArrayList<>();
		for (int place = 1; place < order.size(); place++)
		{
			// The deaths of the bosses left are expected to be noticed.
			boolean kill = place <= splits.size() ? splits.get(place - 1).isKill() : rooms.isBossFight(order, place);
			boolean afterKill = place > 1 && (place - 1 <= splits.size() ? splits.get(place - 2).isKill() : rooms.isBossFight(order, place - 1));
			keys.add(rooms.getSegmentKey(order, place, kill, afterKill));
		}
		return keys;
	}

	/**
	 * @param usual something about each split, in the usual order of the route
	 * @return the same in the order of this run
	 */
	<T> List<T> arrangeSegments(List<T> usual)
	{
		List<T> arranged = new ArrayList<>();
		for (int place = 1; place < order.size(); place++)
		{
			arranged.add(usual.get(rooms.getSegment(order, place)));
		}
		return arranged;
	}

	private void start()
	{
		reset();
		past.clear();
		onlyAttacks = true;
		leaving = false;
		phase = Phase.RUNNING;
	}
}
