package com.osrsspeedrun;

/**
 * The parts of the timer, from top to bottom. The side panel shows them all, and the settings choose those over the game.
 */
enum Section
{
	TITLE,
	SPLITS,
	TIMER,
	/** Beside the time, or on a line of its own when the time is hidden. */
	PERSONAL_BEST,
	/** How long the current split has taken on its own. */
	CURRENT_SPLIT,
	GRAPH,
	PREVIOUS_SEGMENT,
	BEST_POSSIBLE_TIME,
	SUM_OF_BEST
}
