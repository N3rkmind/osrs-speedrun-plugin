package com.osrsspeedrun;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import net.runelite.api.gameval.VarbitID;
import org.junit.Test;

public class HerbiboarTrailTest
{
	private static final int ISLAND = 14652;

	private final HerbiboarTrail trail = new HerbiboarTrail();

	@Test
	public void beginsWithTheFirstTracks()
	{
		assertFalse(update(ISLAND, 0));
		assertTrue(update(ISLAND, 2));
		// More tracks of the same trail.
		assertFalse(update(ISLAND, 1));
		assertFalse(update(ISLAND, 0));
		assertTrue(update(ISLAND, 1));
	}

	@Test
	public void leavesOutATrailThatWasThereAlready()
	{
		assertFalse(update(ISLAND, 1));
		assertFalse(update(12850, 0));
		assertFalse(update(ISLAND, 1));
		trail.reset();
		assertFalse(update(ISLAND, 1));
	}

	private boolean update(int region, int track)
	{
		return trail.update(region, varbit -> varbit == VarbitID.HUNTING_TRAIL_STATE10_3 ? track : 0);
	}
}
