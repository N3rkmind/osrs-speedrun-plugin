package com.osrsspeedrun;

import java.awt.Color;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * How good a finished run is, from the least to the most to celebrate.
 */
@RequiredArgsConstructor
enum Outcome
{
	SLOWER(Color.WHITE),
	/** As fast as the average of the last runs, or faster. */
	FASTER(SplitsPainter.AVERAGE),
	BEST(SplitsPainter.GOLD);

	/** The same everywhere, so that a color always tells how good a time is. */
	@Getter
	private final Color color;

	/**
	 * @param average the average of the runs before this one, empty if there are none
	 */
	static Outcome of(int ticks, boolean personalBest, List<Split> average)
	{
		if (personalBest)
		{
			return BEST;
		}
		return !average.isEmpty() && ticks <= average.get(average.size() - 1).getTicks() ? FASTER : SLOWER;
	}
}
