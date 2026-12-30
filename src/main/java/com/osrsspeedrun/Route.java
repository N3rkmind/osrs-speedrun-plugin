package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * A speedrun that can be timed: what starts it and its steps. Custom ones are saved as JSON, so renaming a field loses them.
 */
@Value
class Route
{
	// The Moons can be fought in any order. This is the usual one, used before there is a personal best.
	static final Route MOONS = new Route("moonsOfPeril", "Moons of Peril", "Boss room entered", null,
		List.of(Step.ECLIPSE, Step.BLUE, Step.BLOOD, Step.CHEST));

	private static final Pattern VERSION = Pattern.compile("(.+) v(\\d{1,6})");

	String id;
	String name;
	String startName;
	/** The key of the event that starts the timer, or null in the built-in route. */
	@Nullable
	String startEvent;
	List<Step> steps;

	/**
	 * Makes a route from events in the order they must happen. The first one starts the timer and the others are its splits.
	 */
	static Route custom(String id, String name, List<GameEvent> events)
	{
		List<Step> steps = new ArrayList<>();
		List<GameEvent> splits = events.subList(1, events.size());
		for (int i = 0; i < splits.size(); i++)
		{
			GameEvent event = splits.get(i);
			String key = event.getKey();
			boolean repeated = splits.stream().filter(other -> other.getKey().equals(key)).count() > 1;
			long number = splits.subList(0, i + 1).stream().filter(other -> other.getKey().equals(key)).count();
			steps.add(new Step(i + ":" + key, repeated ? number + ". " + event.getShortName() : event.getShortName(), key));
		}
		return new Route(id, name, events.get(0).getName(), events.get(0).getKey(), List.copyOf(steps));
	}

	/**
	 * @return whether this is a lap of a course, whose end is also the start of the next one
	 */
	boolean isLap()
	{
		String finish = getFinishEvent();
		return isCustom()
			&& finish.startsWith(GameEvent.Category.LAP + ":")
			&& (startEvent.equals(finish) || startEvent.startsWith(GameEvent.Category.INTERACTION + ":"))
			&& steps.stream().map(Step::getEvent).allMatch(event -> event.equals(finish) || !event.startsWith(GameEvent.Category.LAP + ":"));
	}

	/**
	 * @return the key of the event that ends the run, or null in the built-in route
	 */
	@Nullable
	String getFinishEvent()
	{
		return steps.get(steps.size() - 1).getEvent();
	}

	/**
	 * @return the events a custom route is made of, the first of which starts the timer
	 */
	List<GameEvent> getEvents()
	{
		List<GameEvent> events = new ArrayList<>();
		if (isCustom())
		{
			events.add(GameEvent.ofKey(startEvent));
			steps.forEach(step -> events.add(GameEvent.ofKey(step.getEvent())));
			events.removeIf(Objects::isNull);
		}
		return events;
	}

	/**
	 * @return the name for a changed copy of this route: "Raid" becomes "Raid v2", and that "Raid v3"
	 */
	static String nextVersion(String name, Collection<String> taken)
	{
		Matcher matcher = VERSION.matcher(name);
		String base = matcher.matches() ? matcher.group(1) : name;
		int version = matcher.matches() ? Integer.parseInt(matcher.group(2)) : 1;
		String next;
		do
		{
			version++;
			next = base + " v" + version;
		}
		while (taken.contains(next));
		return next;
	}

	boolean isCustom()
	{
		return startEvent != null;
	}

	/**
	 * @return the step with this id, or null if this route has none
	 */
	@Nullable
	Step getStep(String stepId)
	{
		return steps.stream().filter(step -> step.getId().equals(stepId)).findFirst().orElse(null);
	}

	/**
	 * @return the step of a split, or null if this route has none. The usual start of the route is one if it came later.
	 */
	@Nullable
	Step getStep(Split split)
	{
		return split.isStart() ? new Step(split.getStep(), startName, startEvent) : getStep(split.getStep());
	}

	/**
	 * @return whether the same event can start both routes
	 */
	boolean sharesStart(Route other)
	{
		return isCustom() && other.isCustom() && !Collections.disjoint(new Rooms(this).getStarts(), new Rooms(other).getStarts());
	}

	/**
	 * @return whether a custom route read from the config can be used
	 */
	boolean isValid()
	{
		return id != null && name != null && startName != null && startEvent != null && steps != null && !steps.isEmpty()
			&& steps.stream().allMatch(step -> step != null && step.getId() != null && step.getName() != null && step.getEvent() != null);
	}
}
