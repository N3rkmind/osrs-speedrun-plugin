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
		boolean lapEnded = events.stream().anyMatch(event -> event.getCategory() == GameEvent.Category.LAP);
		return events.stream()
			// The last obstacle ends the lap, which would be the same split twice.
			.filter(event -> !lapEnded || event.getCategory() != GameEvent.Category.OBSTACLE)
			.sorted(Comparator.comparing(GameEvent::getCategory))
			.collect(Collectors.toList());
	}
}
