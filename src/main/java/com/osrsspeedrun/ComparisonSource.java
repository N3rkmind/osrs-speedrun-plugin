package com.osrsspeedrun;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum ComparisonSource
{
	PERSONAL_BEST("Personal best"),
	LAST_RUN("Last run");

	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
