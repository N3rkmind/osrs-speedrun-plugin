package com.osrsspeedrun;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;

@UtilityClass
class TickEvents
{
	/**
	 * Puts the events of one game tick in the order of their categories. The game can send them in any order, and a run
	 * only matches a recorded one if they always come in the same order.
	 */
	static List<GameEvent> arrange(List<GameEvent> events)
	{
		return events.stream()
			.sorted(Comparator.comparing(GameEvent::getCategory))
			.collect(Collectors.toList());
	}
}
