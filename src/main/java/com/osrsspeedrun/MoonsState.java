package com.osrsspeedrun;

import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * What the game reports about the Moons of Peril on one game tick.
 */
@Value
class MoonsState
{
	/** The Moon whose boss room the player is in, or null. The arena itself is elsewhere. */
	@Nullable
	Moon room;
	boolean inCombat;
	Set<Moon> defeated;
	Map<Moon, Integer> kills;
}
