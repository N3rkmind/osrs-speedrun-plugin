package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;

/**
 * Notices the Agility obstacles the player passes, and the start of a training session. An obstacle counts when it gives
 * XP, so a failed one does not. It is named after the object the player clicked last.
 */
class AgilityTraining
{
	static final GameEvent STARTED = new GameEvent(GameEvent.Category.START, "Agility started");

	// Without XP for this many ticks, the next XP counts as a new start.
	private static final int BREAK = 100;

	private int xp = -1;
	private int lastGainTick;
	private boolean training;
	private String clicked;
	private int clickTick;
	private int startTick;

	/**
	 * Forgets the XP, so that the value loaded at login is not taken for a gain.
	 */
	void reset()
	{
		xp = -1;
		training = false;
		clicked = null;
	}

	/**
	 * Supposes that the player is already training, for when that cannot be known.
	 */
	void resume(int currentXp, int tick)
	{
		xp = currentXp;
		training = true;
		lastGainTick = tick;
	}

	/**
	 * Makes the next XP count as a new start.
	 */
	void expectStart()
	{
		training = false;
	}

	void clickObject(String name, int tick)
	{
		// Impatient clicks on the same obstacle do not change when it began.
		if (!name.equals(clicked))
		{
			clickTick = tick;
		}
		clicked = name;
	}

	/**
	 * @return what this XP means, in order, or nothing if there was no gain
	 */
	List<GameEvent> update(int newXp, int tick)
	{
		List<GameEvent> events = new ArrayList<>();
		boolean gained = xp >= 0 && newXp > xp;
		xp = newXp;
		if (gained)
		{
			if (!isTraining(tick))
			{
				startTick = clicked != null && tick - clickTick <= BREAK ? clickTick : tick;
				events.add(STARTED);
			}
			events.add(new GameEvent(GameEvent.Category.OBSTACLE, clicked == null ? "Obstacle" : clicked));
			training = true;
			lastGainTick = tick;
			clicked = null;
		}
		return events;
	}

	/**
	 * @return whether the player passed an obstacle not long ago
	 */
	boolean isTraining(int tick)
	{
		return training && tick - lastGainTick <= BREAK;
	}

	/**
	 * @return the tick of the click on the first obstacle of this session
	 */
	int getStartTick()
	{
		return startTick;
	}
}
