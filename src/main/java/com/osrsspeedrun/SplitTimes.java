package com.osrsspeedrun;

import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * Which times the list of splits shows.
 */
@RequiredArgsConstructor
public enum SplitTimes
{
	TOTAL("Since the start"),
	SEGMENT("Each split alone");

	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}

	/**
	 * @return the time to show for the split at this position, in ticks
	 */
	int of(List<Split> splits, int position)
	{
		return this == SEGMENT ? SplitRows.segment(splits, position) : splits.get(position).getTicks();
	}
}
