package com.osrsspeedrun;

import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.runelite.api.gameval.VarbitID;

/**
 * Notices when a trail of a herbiboar begins, whatever the player inspected for that. The game shows the tracks right away,
 * while the inspecting itself is too short to notice if the player clicks on.
 */
class HerbiboarTrail
{
	static final GameEvent STARTED = new GameEvent(GameEvent.Category.START, "Herbiboar trail started");
	/** To choose from without having been there. */
	static final List<GameEvent> EVENTS = List.of(STARTED, new GameEvent(GameEvent.Category.KILL_COUNT, "herbiboar harvest KC"));

	/** The tracks that are visible on the island, each 0 if it is not. */
	private static final int[] TRACKS = {
		VarbitID.HUNTING_TRAIL_STATE9_0, VarbitID.HUNTING_TRAIL_STATE9_1, VarbitID.HUNTING_TRAIL_STATE9_2, VarbitID.HUNTING_TRAIL_STATE9_3,
		VarbitID.HUNTING_TRAIL_STATE9_4, VarbitID.HUNTING_TRAIL_STATE9_5, VarbitID.HUNTING_TRAIL_STATE9_6, VarbitID.HUNTING_TRAIL_STATE9_7,
		VarbitID.HUNTING_TRAIL_STATE9_8, VarbitID.HUNTING_TRAIL_STATE9_9, VarbitID.HUNTING_TRAIL_STATE10_0, VarbitID.HUNTING_TRAIL_STATE10_1,
		VarbitID.HUNTING_TRAIL_STATE10_2, VarbitID.HUNTING_TRAIL_STATE10_3, VarbitID.HUNTING_TRAIL_STATE10_4, VarbitID.HUNTING_TRAIL_STATE10_5,
		VarbitID.HUNTING_TRAIL_STATE10_6, VarbitID.HUNTING_TRAIL_STATE10_7, VarbitID.HUNTING_TRAIL_STATE10_8, VarbitID.HUNTING_TRAIL_STATE10_9,
		VarbitID.HUNTING_TRAIL_STATE11_0, VarbitID.HUNTING_TRAIL_STATE11_1, VarbitID.HUNTING_TRAIL_STATE11_2, VarbitID.HUNTING_TRAIL_STATE11_3
	};
	/** The mushroom forest and what is around it. */
	private static final Set<Integer> REGIONS = Set.of(14651, 14652, 14907, 14908);

	/** Whether there were tracks in the last tick, or null if the player was elsewhere. */
	@Nullable
	private Boolean visible;

	/**
	 * @param region where the player is
	 * @param varbits gives the value of a varbit
	 * @return whether a trail began since the last tick
	 */
	boolean update(int region, IntUnaryOperator varbits)
	{
		if (!REGIONS.contains(region))
		{
			visible = null;
			return false;
		}
		Boolean before = visible;
		visible = IntStream.of(TRACKS).anyMatch(track -> varbits.applyAsInt(track) != 0);
		// A trail that was there on arrival began earlier.
		return visible && Boolean.FALSE.equals(before);
	}

	void reset()
	{
		visible = null;
	}
}
