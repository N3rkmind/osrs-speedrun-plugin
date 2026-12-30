package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;

/**
 * The events a route can be made of without doing them first: those of the Moons, and any that happened before.
 */
class KnownEvents
{
	private static final int MAX_SEEN = 60;
	private static final int MAX_USED = 15;

	// Replaced rather than changed, because the side panel reads it on another thread.
	private volatile List<GameEvent> seen = List.of();
	private volatile List<GameEvent> used = List.of();

	/**
	 * Starts over with events that were saved earlier. Anything unreadable in them is left out.
	 */
	void load(List<GameEvent> saved)
	{
		seen = List.of();
		saved.stream()
			.filter(event -> event != null && event.getCategory() != null && event.getName() != null)
			// Early versions had this event, which no longer happens.
			.filter(event -> !event.getName().equals("Agility started"))
			.forEach(this::add);
	}

	/**
	 * @return whether the event is new, so that it has to be saved
	 */
	boolean add(GameEvent event)
	{
		// Nobody can plan on a collection log item, and there would be too many clicks to choose from.
		if (event.getCategory() == GameEvent.Category.INTERACTION || event.getCategory() == GameEvent.Category.COLLECTION_LOG || contains(getMoonEvents(), event) || contains(seen, event))
		{
			return false;
		}
		List<GameEvent> updated = new ArrayList<>(seen);
		if (updated.size() == MAX_SEEN)
		{
			updated.remove(0);
		}
		updated.add(new GameEvent(event.getCategory(), event.getName()));
		seen = List.copyOf(updated);
		return true;
	}

	/**
	 * Remembers what the player used until the game is closed.
	 */
	void use(GameEvent event)
	{
		List<GameEvent> updated = new ArrayList<>(used);
		updated.removeIf(other -> other.getKey().equals(event.getKey()));
		updated.add(0, event);
		used = List.copyOf(updated.subList(0, Math.min(updated.size(), MAX_USED)));
	}

	/**
	 * @return what the player used lately, the latest first
	 */
	List<GameEvent> getUsed()
	{
		return used;
	}

	List<GameEvent> getSeen()
	{
		return seen;
	}

	/**
	 * @return the events of the Moons of Peril, in the usual order of a run
	 */
	static List<GameEvent> getMoonEvents()
	{
		List<GameEvent> events = new ArrayList<>();
		for (Moon moon : Moon.values())
		{
			events.add(MoonEvents.roomEntered(moon));
			events.add(MoonEvents.fightStarted(moon));
			events.add(MoonEvents.defeated(moon));
		}
		events.add(new GameEvent(GameEvent.Category.KILL_COUNT, ChatEvents.MOONS_KC));
		return events;
	}

	private static boolean contains(List<GameEvent> events, GameEvent event)
	{
		return events.stream().anyMatch(other -> other.getKey().equals(event.getKey()));
	}
}
