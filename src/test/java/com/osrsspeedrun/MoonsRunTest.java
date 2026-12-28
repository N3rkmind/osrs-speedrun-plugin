package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

public class MoonsRunTest
{
	private final MoonsRun run = new MoonsRun();
	private final Set<Moon> defeated = EnumSet.noneOf(Moon.class);
	private final Map<Moon, Integer> kills = new EnumMap<>(Moon.class);

	private MoonsRun.Event tick(boolean inRoom)
	{
		return run.update(new MoonsState(inRoom ? Moon.ECLIPSE : null, false, EnumSet.copyOf(defeated), new EnumMap<>(kills)));
	}

	private void ticks(int count)
	{
		for (int i = 0; i < count; i++)
		{
			assertEquals(MoonsRun.Event.NONE, tick(false));
		}
	}

	private void start()
	{
		tick(false);
		assertEquals(MoonsRun.Event.STARTED, tick(true));
	}

	@Test
	public void timesAFullRunInAnyOrder()
	{
		start();
		ticks(99);
		defeated.add(Moon.ECLIPSE);
		assertEquals(MoonsRun.Event.SPLIT, tick(true));
		ticks(99);
		defeated.add(Moon.BLOOD);
		assertEquals(MoonsRun.Event.SPLIT, tick(true));
		ticks(99);
		defeated.add(Moon.BLUE);
		assertEquals(MoonsRun.Event.SPLIT, tick(true));
		ticks(19);
		defeated.clear();
		assertEquals(MoonsRun.Event.FINISHED, tick(false));

		assertEquals(List.of(new Split(Step.ECLIPSE, 100), new Split(Step.BLOOD, 200), new Split(Step.BLUE, 300),
			new Split(Step.CHEST, 320)), run.getSplits());
		ticks(10);
		assertEquals(320, run.getTicks());
	}

	@Test
	public void splitsOnceWhenTheKillCountAndTheFlagChangeOnDifferentTicks()
	{
		kills.put(Moon.BLUE, 41);
		start();
		kills.put(Moon.BLUE, 42);
		assertEquals(MoonsRun.Event.SPLIT, tick(true));
		assertEquals(MoonsRun.Event.NONE, tick(true));
		defeated.add(Moon.BLUE);
		assertEquals(MoonsRun.Event.NONE, tick(true));
		assertEquals(1, run.getSplits().size());
	}

	@Test
	public void doesNotStartWhenLoggingInInsideABossRoom()
	{
		assertEquals(MoonsRun.Event.NONE, tick(true));
		assertEquals(MoonsRun.Phase.WAITING, run.getPhase());
	}

	@Test
	public void doesNotStartWithAMoonAlreadyDefeated()
	{
		defeated.add(Moon.BLOOD);
		tick(false);
		assertEquals(MoonsRun.Event.NONE, tick(true));
	}

	@Test
	public void cancelsWhenTheChestIsOpenedEarly()
	{
		start();
		defeated.add(Moon.BLOOD);
		tick(true);
		defeated.clear();
		assertEquals(MoonsRun.Event.CANCELLED, tick(false));
		assertTrue(run.getSplits().isEmpty());
	}

	@Test
	public void startsAgainAfterTheChest()
	{
		start();
		defeated.addAll(EnumSet.allOf(Moon.class));
		assertEquals(MoonsRun.Event.SPLIT, tick(true));
		assertEquals(MoonsRun.Event.NONE, tick(false));
		defeated.clear();
		assertEquals(MoonsRun.Event.FINISHED, tick(false));

		assertEquals(MoonsRun.Event.NONE, tick(false));
		assertEquals(MoonsRun.Phase.FINISHED, run.getPhase());
		assertEquals(MoonsRun.Event.STARTED, tick(true));
		assertEquals(0, run.getTicks());
		assertTrue(run.getSplits().isEmpty());
	}
}
