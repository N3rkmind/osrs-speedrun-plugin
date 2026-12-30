package com.osrsspeedrun;

import lombok.RequiredArgsConstructor;

/**
 * How the end of a run is celebrated. Each one adds to the one before.
 */
@RequiredArgsConstructor
public enum FinishEffect
{
	NONE("Nothing"),
	LIGHT("Light"),
	SPEED_LINES("Light and speed lines");

	private final String displayName;

	/** Not in the config itself, because RuneLite answers null there for anything that is no setting. */
	static FinishEffect of(SpeedrunConfig config, Outcome outcome)
	{
		switch (outcome)
		{
			case BEST:
				return config.bestEffect();
			case FASTER:
				return config.betterEffect();
			default:
				return config.finishEffect();
		}
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
