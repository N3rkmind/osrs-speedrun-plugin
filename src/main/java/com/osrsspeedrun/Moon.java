package com.osrsspeedrun;

import javax.annotation.Nullable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

@Getter
@RequiredArgsConstructor
enum Moon
{
	ECLIPSE(Step.ECLIPSE, VarbitID.PMOON_BOSS_ECLIPSE_DEAD, VarPlayerID.PMOON_ECLIPSE_KILLS, ObjectID.PMOON_ENTRY_STATUE_ECLIPSE),
	BLUE(Step.BLUE, VarbitID.PMOON_BOSS_BLUE_DEAD, VarPlayerID.PMOON_BLUE_KILLS, ObjectID.PMOON_ENTRY_STATUE_BLUE),
	BLOOD(Step.BLOOD, VarbitID.PMOON_BOSS_BLOOD_DEAD, VarPlayerID.PMOON_BLOOD_KILLS, ObjectID.PMOON_ENTRY_STATUE_BLOOD);

	private final Step step;
	private final int defeatedVarbit;
	private final int killsVarp;
	private final int statueObjectId;

	/**
	 * @return the Moon whose boss room has this entry statue, or null if the object is something else
	 */
	@Nullable
	static Moon ofStatue(int objectId)
	{
		for (Moon moon : values())
		{
			if (moon.statueObjectId == objectId)
			{
				return moon;
			}
		}
		return null;
	}
}
