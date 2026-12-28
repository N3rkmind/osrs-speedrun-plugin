package com.osrsspeedrun;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * The short messages that rise on the screen like XP drops. Used only on the client thread.
 */
class EventDrops
{
	static final long DURATION_NANOS = TimeUnit.MILLISECONDS.toNanos(3500);

	// Messages that arrive together start one after the other, so that they do not overlap.
	static final long GAP_NANOS = TimeUnit.MILLISECONDS.toNanos(800);

	private final Deque<Drop> drops = new ArrayDeque<>();

	void add(GameEvent event, long now)
	{
		long start = drops.isEmpty() ? now : Math.max(now, drops.getLast().start + GAP_NANOS);
		drops.add(new Drop(event, start));
	}

	void clear()
	{
		drops.clear();
	}

	/**
	 * Passes on each visible message with its progress, from 0 when it appears to 1 when it is gone.
	 */
	void forEachVisible(long now, BiConsumer<GameEvent, Float> consumer)
	{
		drops.removeIf(drop -> now - drop.start >= DURATION_NANOS);
		for (Drop drop : drops)
		{
			if (now >= drop.start)
			{
				consumer.accept(drop.event, (now - drop.start) / (float) DURATION_NANOS);
			}
		}
	}

	boolean isEmpty()
	{
		return drops.isEmpty();
	}

	private static class Drop
	{
		private final GameEvent event;
		private final long start;

		private Drop(GameEvent event, long start)
		{
			this.event = event;
			this.start = start;
		}
	}
}
