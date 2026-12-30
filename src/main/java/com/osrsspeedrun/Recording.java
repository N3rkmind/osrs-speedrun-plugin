package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;
import lombok.Value;
import net.runelite.api.Skill;

/**
 * The list of what the player does while a speedrun is made, or of what they did then when it is edited later.
 */
class Recording
{
	/** A recording left on by mistake stops growing here. */
	static final int MAX_LINES = 1000;

	/**
	 * What the side panel shows of it. It is immutable, so it can be read outside the client thread.
	 */
	@Value
	static class View
	{
		List<RecordedEvent> lines;
		/** Whether what the player does is left out, because they are choosing now. */
		boolean paused;
		boolean full;
		/** The speedrun being edited, or null for a new one. */
		@Nullable
		Route edited;
		/** Whether other events make a new version, because the speedrun has times that would be lost. */
		boolean versioned;
	}

	private final List<RecordedEvent> lines = new ArrayList<>();
	private int nextNumber;
	@Getter
	private boolean paused;
	/** What the player is doing now, shown last until it counts. Null if it counted already. */
	@Nullable
	private RecordedEvent begun;
	/** What was taken back before it counted. */
	@Nullable
	private String undone;
	@Getter
	@Nullable
	private final Route edited;
	private final boolean versioned;
	/** The account that did the run, or null if nothing happened yet. */
	@Getter
	@Nullable
	private String account;
	@Getter
	@Setter
	@Nullable
	private RaidMode mode;
	private boolean interrupted;

	Recording()
	{
		edited = null;
		versioned = false;
	}

	/**
	 * @param saved everything that happened when the speedrun was made
	 */
	Recording(Route edited, List<RecordedEvent> saved, boolean versioned)
	{
		this.edited = edited;
		this.versioned = versioned;
		paused = true;
		saved.forEach(line -> lines.add(line.withNumber(nextNumber++)));
	}

	/**
	 * Shows what the player began to do, which may only count much later. Attacks share a line, so they wait.
	 */
	void begin(GameEvent event, @Nullable Integer item)
	{
		undone = null;
		begun = paused || isFull() || event.isAttack() ? null : new RecordedEvent(nextNumber, event, null, 1, null, item, null, null);
	}

	void forgetBegun()
	{
		begun = null;
	}

	void setPaused(boolean paused)
	{
		if (paused && begun != null)
		{
			// The player saw it in the list, so it stays there.
			lines.add(begun);
			nextNumber++;
		}
		begun = null;
		this.paused = paused;
	}

	/**
	 * Adds something the player did. Attacks on the same kind of monster share a line until the player does something else.
	 */
	void add(GameEvent event, int tick, @Nullable Skill skill, @Nullable Integer item, @Nullable String account)
	{
		if (paused)
		{
			return;
		}
		if (event.getCategory() == GameEvent.Category.INTERACTION)
		{
			begun = null;
			boolean takenBack = event.getKey().equals(undone);
			undone = null;
			if (takenBack)
			{
				return;
			}
		}
		if (interrupted || !Objects.equals(account, this.account))
		{
			// Game ticks do not pass while logged out, so the times before and after cannot be compared.
			lines.replaceAll(line -> line.withTick(null));
			interrupted = false;
			this.account = account;
		}
		for (int i = lines.size() - 1; event.isAttack() && i >= 0 && lines.get(i).getEvent().isAttack(); i--)
		{
			RecordedEvent line = lines.get(i);
			if (line.getEvent().getKey().equals(event.getKey()))
			{
				lines.set(i, line.withTimes(line.getTimes() + 1));
				return;
			}
		}
		if (!isFull())
		{
			lines.add(new RecordedEvent(nextNumber++, event, tick, 1, skill, item, null, null));
		}
	}

	/**
	 * Adds an event the player chose from the menu.
	 */
	void pick(GameEvent event)
	{
		if (!isFull())
		{
			lines.add(new RecordedEvent(nextNumber++, event, null, 1, null, null, true, null));
		}
	}

	void undo()
	{
		if (begun != null)
		{
			undone = begun.getEvent().getKey();
			begun = null;
		}
		else if (!lines.isEmpty())
		{
			lines.remove(lines.size() - 1);
		}
	}

	void clear()
	{
		lines.clear();
		begun = null;
		paused = false;
	}

	/**
	 * Notes that the player left the game.
	 */
	void interrupt()
	{
		interrupted = true;
		begun = null;
	}

	private boolean isFull()
	{
		return lines.size() >= MAX_LINES;
	}

	View getView()
	{
		List<RecordedEvent> shown = new ArrayList<>(lines);
		if (begun != null)
		{
			// The number is that of the next line, so that it stays the same line once it counts.
			shown.add(begun.withNumber(nextNumber));
		}
		return new View(List.copyOf(shown), paused, isFull(), edited, versioned);
	}
}
