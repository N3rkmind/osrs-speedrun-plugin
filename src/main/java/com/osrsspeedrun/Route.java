package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;

/**
 * A speedrun that can be timed: what starts it and its steps. Custom ones are saved as JSON, so renaming a field loses them.
 */
@Value
class Route
{
	// The Moons can be fought in any order. This is the usual one, used before there is a personal best.
	static final Route MOONS = new Route("moonsOfPeril", "Moons of Peril", "Boss room entered", null,
		List.of(Step.ECLIPSE, Step.BLUE, Step.BLOOD, Step.CHEST), null);

	// Made from a recorded run. Saved records refer to its id and to the order of its events, so neither can change.
	static final Route TOMBS = custom("1b999455-a417-43b5-8654-c1d4ad14e06e", "Tombs of Amascut", List.of(
		GameEvent.interaction("Quick-Enter", "Path of Crondis"),
		new GameEvent(GameEvent.Category.START, "Zebak fight started"),
		GameEvent.interaction("Quick-Enter", "Path of Scabaras"),
		new GameEvent(GameEvent.Category.START, "Kephri fight started"),
		GameEvent.interaction("Quick-Enter", "Path of Het"),
		new GameEvent(GameEvent.Category.START, "Akkha fight started"),
		GameEvent.interaction("Quick-Enter", "Path of Apmeken"),
		new GameEvent(GameEvent.Category.START, "Ba-Ba fight started"),
		GameEvent.interaction("Begin", "Osmumten"),
		new GameEvent(GameEvent.Category.START, "Elidinis' Warden fight started"),
		new GameEvent(GameEvent.Category.START, "Tumeken's Warden fight started"),
		new GameEvent(GameEvent.Category.KILL_COUNT, "Tombs of Amascut KC")));

	// Made from a recorded run too, with the same limits.
	static final Route TITHE_FARM = custom("455f3e49-b13d-4951-b312-98bb467912ad", "x25 Tithe Farm", Stream.of(
		Collections.nCopies(25, GameEvent.interaction("Use", "Logavano seed -> Tithe patch")),
		Collections.nCopies(50, GameEvent.interaction("Water", "Logavano plant")),
		Collections.nCopies(25, GameEvent.interaction("Harvest", "Logavano plant")))
		.flatMap(List::stream).collect(Collectors.toList()));

	static final Route HERBIBOAR = custom("74f20ab1-17f5-4d34-8619-fb03c70264b7", "Herbiboar", List.of(
		HerbiboarTrail.STARTED,
		new GameEvent(GameEvent.Category.KILL_COUNT, "herbiboar harvest KC")));

	/** The speedruns that come with the plugin. Everyone has the same ones, so they cannot be edited or deleted. */
	static final List<Route> VERIFIED = List.of(MOONS, TOMBS, TITHE_FARM, HERBIBOAR);

	/** By id, for those past their first version. */
	private static final Map<String, Integer> VERSIONS = Map.of();

	private static final Pattern VERSION = Pattern.compile("(.+) v(\\d{1,6})");

	String id;
	String name;
	/** What the player calls the start, or the name of its event. */
	@With
	String startName;
	/** The key of the event that starts the timer, or null in the Moons of Peril. */
	@Nullable
	String startEvent;
	List<Step> steps;
	/** The keys of what can start the timer instead, for a run that does not always begin the same way. Null if nothing can. */
	@With
	@Nullable
	List<String> otherStarts;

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
		return new Route(id, name, events.get(0).getName(), events.get(0).getKey(), List.copyOf(steps), null);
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
	 * @return whether the player gave the start a name of its own
	 */
	boolean hasNamedStart()
	{
		return isCustom() && !startEvent.endsWith(":" + startName);
	}

	boolean hasOtherStarts()
	{
		return otherStarts != null && !otherStarts.isEmpty();
	}

	/**
	 * @return whether both are made of the same events, so that their times can be compared
	 */
	boolean hasSameEvents(Route other)
	{
		return RouteDetails.keys(getEvents()).equals(RouteDetails.keys(other.getEvents()))
			&& (hasOtherStarts() ? otherStarts.equals(other.otherStarts) : !other.hasOtherStarts());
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

	/**
	 * @return whether this is made of events, as all but the Moons of Peril are
	 */
	boolean isCustom()
	{
		return startEvent != null;
	}

	/**
	 * @return whether this comes with the plugin, or takes the place of one that does
	 */
	/**
	 * @return which version of a speedrun that comes with the plugin this is. It goes up when an update changes its events.
	 */
	int getVersion()
	{
		return VERSIONS.getOrDefault(id, 1);
	}

	boolean isVerified()
	{
		return VERIFIED.stream().anyMatch(route -> route.getId().equals(id));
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
			&& (otherStarts == null || otherStarts.stream().allMatch(Objects::nonNull))
			&& steps.stream().allMatch(step -> step != null && step.getId() != null && step.getName() != null && step.getEvent() != null);
	}
}
