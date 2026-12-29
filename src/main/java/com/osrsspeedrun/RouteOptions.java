package com.osrsspeedrun;

import javax.annotation.Nullable;
import lombok.Value;

/**
 * What the player chose for one speedrun only. Anything not chosen is null, and follows the settings.
 */
@Value
class RouteOptions
{
	static final RouteOptions DEFAULT = new RouteOptions(null, null, null);

	@Nullable
	TimeFormat timeFormat;
	@Nullable
	SplitTimes splitTimes;
	@Nullable
	ComparisonSource comparison;

	TimeFormat getTimeFormat(SpeedrunConfig config)
	{
		return timeFormat == null ? config.timeFormat() : timeFormat;
	}

	SplitTimes getSplitTimes(SpeedrunConfig config)
	{
		return splitTimes == null ? config.splitTimes() : splitTimes;
	}

	ComparisonSource getComparison(SpeedrunConfig config)
	{
		return comparison == null ? config.comparison() : comparison;
	}
}
