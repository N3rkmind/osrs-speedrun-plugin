package com.osrsspeedrun;

import lombok.Value;

/**
 * A defeated Moon and the time since the start of the run, in game ticks.
 */
@Value
class Split
{
	Moon moon;
	int ticks;
}
