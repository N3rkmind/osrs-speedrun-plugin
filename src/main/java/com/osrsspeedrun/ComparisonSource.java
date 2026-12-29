package com.osrsspeedrun;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum ComparisonSource
{
	PERSONAL_BEST("Personal best", "PB"),
	LAST_RUN("Last run", "Last"),
	AVERAGE("Average", "Avg");

	private final String displayName;
	/** For the graph, where there is little room. */
	@Getter
	private final String shortName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
