package com.osrsspeedrun;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The steps of a Moons of Peril run, each with its own split. Saved by name, so renaming one loses saved records.
 */
@Getter
@RequiredArgsConstructor
enum Step
{
	// The Moons can be fought in any order. This is the usual one, used before there is a personal best.
	ECLIPSE("Eclipse Moon"),
	BLUE("Blue Moon"),
	BLOOD("Blood Moon"),
	CHEST("Lunar Chest");

	private final String displayName;
}
