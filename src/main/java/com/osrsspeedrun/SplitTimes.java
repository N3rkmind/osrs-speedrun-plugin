package com.osrsspeedrun;

import java.util.List;
import javax.annotation.Nullable;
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
	 * @return the time to show for the split at this position, in ticks, or null if it is not known
	 */
	@Nullable
	Integer of(List<Split> splits, int position)
	{
		if (this == SEGMENT)
		{
			return SplitRows.segment(splits, position);
		}
		return splits.get(position).isMissed() ? null : Integer.valueOf(splits.get(position).getTicks());
	}
}
