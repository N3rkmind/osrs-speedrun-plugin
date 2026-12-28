package com.osrsspeedrun;

import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;

/**
 * Finds out which clicks become an interaction. A click is only a plan: it counts once the player is at its target and
 * starts to do something, and is forgotten if the player clicks something else or walks away before that.
 */
@Slf4j
class Interactions
{
	// Clicks on what was just used are impatience for this many ticks after the last one.
	private static final int REPEAT = 10;
	// Some obstacles, such as a rope over a gap, begin a few tiles away.
	private static final int REACH = 5;
	// Moving more tiles than running in one tick means the player is being carried, by a jump for example.
	private static final int RUN = 2;
	// How long the player has to stand next to something without an animation, such as a door, to have used it.
	private static final int STAND = 2;

	private String plannedTarget;
	private GameEvent planned;
	private int plannedTick;
	private String usedTarget;
	private int usedTick;
	private boolean wasBusy;

	/**
	 * @param target identifies what was clicked, so that two obstacles with the same name are not mixed up
	 */
	void click(String target, GameEvent event, int tick)
	{
		if (target.equals(usedTarget) && tick - usedTick <= REPEAT)
		{
			usedTick = tick;
			return;
		}
		if (!target.equals(plannedTarget))
		{
			plannedTarget = target;
			planned = event;
			plannedTick = tick;
		}
	}

	boolean isPlanning()
	{
		return planned != null;
	}

	/**
	 * Forgets the click that did not become an interaction yet.
	 */
	void cancel()
	{
		plannedTarget = null;
		planned = null;
	}

	/**
	 * Makes the next use of the same thing count again.
	 */
	void forgetUsed()
	{
		usedTarget = null;
	}

	void reset()
	{
		cancel();
		forgetUsed();
		wasBusy = false;
	}

	/**
	 * Looks at the player once per game tick.
	 *
	 * @param animating whether the player does something other than standing and walking
	 * @param moved how many tiles the player moved since the last tick
	 * @param distance how many tiles away the target of the click is, or 0 if the player is already facing it from afar
	 * @return the interaction that just began, or null
	 */
	@Nullable
	GameEvent update(boolean animating, int moved, int distance, int tick)
	{
		boolean busy = animating || moved > RUN;
		// What the player was already doing belongs to an earlier click.
		boolean began = busy && !wasBusy && distance <= REACH;
		boolean stands = !busy && moved == 0 && distance <= 1 && tick - plannedTick >= STAND;
		wasBusy = busy;
		if (planned == null || tick <= plannedTick || !began && !stands)
		{
			return null;
		}
		GameEvent event = planned;
		log.debug("Interaction {}: {}, {} tiles away, {} ticks after the click", event.getName(), began ? "began" : "standing",
			distance, tick - plannedTick);
		usedTarget = plannedTarget;
		usedTick = tick;
		cancel();
		return event;
	}
}
