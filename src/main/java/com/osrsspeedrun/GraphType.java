package com.osrsspeedrun;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum GraphType
{
	CURVE("Ghost curve"),
	GAP("Ahead or behind");

	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
