package com.osrsspeedrun;

import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;

/**
 * What the player chose for one speedrun only. Anything not chosen is null, and follows the settings. Saved as JSON, so
 * renaming a field loses it.
 */
@Value
@With
class RouteOptions
{
	static final RouteOptions DEFAULT = new RouteOptions(null, null, null, null, null);

	@Nullable
	TimeFormat timeFormat;
	@Nullable
	SplitTimes splitTimes;
	@Nullable
	ComparisonSource comparison;
	/** Only used while the player lets each speedrun have its own. */
	@Nullable
	Look look;
	/** How many of the last runs to show, and to use for the average. More of them stay saved. */
	@Nullable
	Integer runs;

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

	int getRuns(SpeedrunConfig config)
	{
		return runs == null ? config.historySize() : runs;
	}

	/**
	 * @return these options with the other ones where nothing was chosen
	 */
	RouteOptions orElse(RouteOptions other)
	{
		return new RouteOptions(timeFormat == null ? other.timeFormat : timeFormat, splitTimes == null ? other.splitTimes : splitTimes,
			comparison == null ? other.comparison : comparison, look == null ? other.look : look, runs == null ? other.runs : runs);
	}

	/**
	 * @return these options with the settings of the plugin where nothing was chosen
	 */
	RouteOptions resolve(SpeedrunConfig config, Look pluginLook)
	{
		return new RouteOptions(getTimeFormat(config), getSplitTimes(config), getComparison(config), look == null ? pluginLook : look, getRuns(config));
	}
}
