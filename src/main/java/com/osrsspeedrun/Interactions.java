package com.osrsspeedrun;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Skill;

/**
 * Finds out which clicks become an interaction. A click is only a plan: it is forgotten if the player clicks something else
 * or walks away before starting to do something at its target. After that it counts when it gives XP, or when the player is
 * done if it gives none.
 */
@Slf4j
class Interactions
{
	// Clicks on what was just used are impatience for this many ticks after the last one.
	private static final int REPEAT = 10;
	static final int NONE = -1;
	// Some obstacles, such as a rope over a gap, begin a few tiles away.
	private static final int REACH = 5;
	// Moving more tiles than running in one tick means the player is being carried, by a jump for example.
	static final int RUN = 2;
	// Moving more tiles than this in one tick means the player is somewhere else, which no obstacle does.
	private static final int FAR = 20;
	// How long the player has to stand next to something to have reached it.
	private static final int STAND = 2;
	// Without XP this many ticks after the player stopped, none will come.
	private static final int DONE = 3;
	// Some obstacles only begin after standing next to them for a few ticks.
	private static final int WAIT = 8;

	private String plannedTarget;
	private GameEvent planned;
	private int plannedTick;
	private String usedTarget;
	private int usedTick;
	private boolean wasBusy;
	private int lastActivity = NONE;
	/** What the player is doing, until it counts. */
	private GameEvent current;
	private int quietTicks;
	/** What the player began to do in the last tick, or null. */
	private GameEvent begun;
	/** Whether the game loaded another area since the last tick. */
	private boolean loaded;
	/** Whether the item used on the target of the click left the inventory since the last tick. */
	private boolean spent;
	/** Whether the player clicked to walk elsewhere since the last tick. */
	private boolean leaving;
	/** Whether the player only stood there so far, as for a door. */
	private boolean waiting;
	/** The Agility obstacles. Without XP they failed, so they do not count. */
	private final Set<String> obstacles = new HashSet<>();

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
		leaving = false;
		if (!target.equals(plannedTarget))
		{
			log.debug("Click {} at tick {}{}", event.getName(), tick, planned == null ? "" : ", instead of " + planned.getName());
			plannedTarget = target;
			planned = event;
			plannedTick = tick;
		}
	}

	/**
	 * Forgets the click because the player walks elsewhere. During an obstacle that is only a click ahead, and the player
	 * may already be on the next one. It is only forgotten on the next tick, because the game may have begun it already.
	 */
	void walk()
	{
		leaving = !wasBusy;
	}

	/**
	 * Forgets the click that did not become an interaction yet.
	 */
	void cancel()
	{
		if (planned != null)
		{
			log.debug("Click {} is done with", planned.getName());
		}
		plannedTarget = null;
		planned = null;
		leaving = false;
	}

	/**
	 * Notes that the game loaded another area, by walking there or by being taken there.
	 */
	void load()
	{
		loaded = true;
	}

	/**
	 * Notes that the item used on the target of the click left the inventory. That shows the use began, also when its
	 * animation follows that of the one before without a stop.
	 */
	void spend()
	{
		spent = true;
	}

	/**
	 * Makes the next use of the same thing count again.
	 */
	void forgetUsed()
	{
		usedTarget = null;
	}

	/**
	 * @return what the player just began to do, once
	 */
	@Nullable
	GameEvent takeBegun()
	{
		GameEvent event = begun;
		begun = null;
		return event;
	}

	void reset()
	{
		cancel();
		begun = null;
		forgetUsed();
		current = null;
		loaded = false;
		spent = false;
		wasBusy = false;
		lastActivity = NONE;
	}

	/**
	 * Looks at the player once per game tick.
	 *
	 * @param activity the animation of what the player does other than standing and walking, or {@link #NONE}
	 * @param moved how many tiles the player moved since the last tick
	 * @param distance how many tiles away the target of the click is, or 0 if the player is already facing it from afar
	 * @param gained a skill that got XP since the last tick, Agility before any other, or null
	 * @return the interaction that counts now, or null
	 */
	@Nullable
	GameEvent update(int activity, int moved, int distance, @Nullable Skill gained, int tick)
	{
		begun = null;
		boolean left = moved > FAR || loaded && moved > RUN;
		loaded = false;
		boolean busy = activity != NONE || moved > RUN;
		// What the player was already doing belongs to an earlier click.
		// Some obstacles go straight on into the next one, so there another animation is a new start.
		boolean next = current == null && activity != NONE && activity != lastActivity;
		boolean began = busy && (!wasBusy || next) && distance <= REACH || spent && distance <= 1;
		if (leaving && !(began && tick > plannedTick && (activity != NONE || spent)))
		{
			cancel();
		}
		spent = false;
		lastActivity = activity;
		boolean stands = !busy && moved == 0 && distance <= 1 && tick - plannedTick >= STAND;
		wasBusy = busy;
		quietTicks = busy || moved > 0 ? 0 : quietTicks + 1;

		if (gained == Skill.AGILITY && current == null && planned != null && tick > plannedTick)
		{
			// Some obstacles begin right out of the one before, so their beginning cannot be seen.
			current = planned;
			begun = planned;
			usedTarget = plannedTarget;
			usedTick = tick;
			cancel();
		}
		if (gained != null && current != null)
		{
			// Before looking at the next click, which often comes before the XP of this one.
			if (gained == Skill.AGILITY)
			{
				obstacles.add(current.getKey());
			}
			return finish("gave XP", tick);
		}
		if (planned != null && tick > plannedTick && (began || stands))
		{
			log.debug("Interaction {} {}: {} tiles away, {} ticks after the click", planned.getName(), began ? "began" : "stands",
				distance, tick - plannedTick);
			GameEvent before = current != null && !obstacles.contains(current.getKey()) ? finish("is over", tick) : null;
			current = planned;
			begun = planned;
			waiting = !began;
			quietTicks = 0;
			usedTarget = plannedTarget;
			usedTick = tick;
			cancel();
			return left && before == null ? finish("led elsewhere", tick) : before;
		}
		if (current != null && left && !obstacles.contains(current.getKey()))
		{
			// What was used is in another room now. Without this it would go on until the player stands still.
			return finish("led elsewhere", tick);
		}
		waiting &= !busy;
		boolean over = waiting ? moved > 0 || quietTicks >= WAIT : quietTicks >= DONE;
		if (current != null && over && !obstacles.contains(current.getKey()))
		{
			return finish("is over", tick);
		}
		return null;
	}

	private GameEvent finish(String reason, int tick)
	{
		log.debug("Interaction {} {} at tick {}", current.getName(), reason, tick);
		GameEvent event = current;
		current = null;
		return event;
	}
}
