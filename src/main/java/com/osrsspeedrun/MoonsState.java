package com.osrsspeedrun;

import java.util.Map;
import java.util.Set;
import lombok.Value;

/**
 * What the game reports about the Moons of Peril on one game tick.
 */
@Value
class MoonsState
{
	boolean inBossRoom;
	boolean inCombat;
	Set<Moon> defeated;
	Map<Moon, Integer> kills;
}
