package com.osrsspeedrun;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum GraphType
{
	BOTH("Both"),
	GAP("Ahead or behind"),
	CURVE("Ghost curve");

	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
