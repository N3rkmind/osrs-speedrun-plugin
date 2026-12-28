package com.osrsspeedrun;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

@Getter
@RequiredArgsConstructor
enum Moon
{
	// The usual kill order, which is how they are listed before there is a personal best.
	ECLIPSE("Eclipse Moon", VarbitID.PMOON_BOSS_ECLIPSE_DEAD, VarPlayerID.PMOON_ECLIPSE_KILLS, ObjectID.PMOON_ENTRY_STATUE_ECLIPSE),
	BLUE("Blue Moon", VarbitID.PMOON_BOSS_BLUE_DEAD, VarPlayerID.PMOON_BLUE_KILLS, ObjectID.PMOON_ENTRY_STATUE_BLUE),
	BLOOD("Blood Moon", VarbitID.PMOON_BOSS_BLOOD_DEAD, VarPlayerID.PMOON_BLOOD_KILLS, ObjectID.PMOON_ENTRY_STATUE_BLOOD);

	private final String displayName;
	private final int defeatedVarbit;
	private final int killsVarp;
	private final int statueObjectId;

	static boolean isStatue(int objectId)
	{
		for (Moon moon : values())
		{
			if (moon.statueObjectId == objectId)
			{
				return true;
			}
		}
		return false;
	}
}
