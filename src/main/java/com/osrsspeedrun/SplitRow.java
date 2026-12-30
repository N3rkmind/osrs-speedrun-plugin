package com.osrsspeedrun;

import java.awt.Color;
import lombok.Value;

/**
 * One line of the overlay, ready to draw.
 */
@Value
class SplitRow
{
	Step step;
	/** What to call it, see {@link SplitNames}. */
	String name;
	String delta;
	Color deltaColor;
	String time;
	boolean done;
	boolean current;
}
