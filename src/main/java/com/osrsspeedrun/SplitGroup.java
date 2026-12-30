package com.osrsspeedrun;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * One line of the list for several splits: a room of the Tombs of Amascut, or, when a speedrun has too many splits to show
 * each, the same event several times in a row, such as watering 40 plants. The splits themselves are still timed one by one.
 */
@Value
class SplitGroup
{
	/** The most lines the list over the game has. */
	static final int MAX_LINES = 15;

	String name;
	/** The position of its first split. */
	int from;
	/** The position after its last split. */
	int to;
	/** How often the event happened so far. */
	int count;
	/** How often it happens in all, or 1 if this is a single split. */
	int size;
	String delta;
	Color deltaColor;
	String time;
	boolean done;
	boolean current;
	/** Whether this is a room of a raid. Its splits are long, so they are listed while the player is in it. */
	boolean room;

	/**
	 * @param rows the line of each split
	 * @param start the key of the event that started this run, or null if it is no event
	 * @param comparison the splits to compare with, in the order of this run
	 * @return the lines to show instead, or nothing if there are no rooms and few enough splits to show them all
	 */
	static List<SplitGroup> build(List<SplitRow> rows, @Nullable String start, Run.Phase phase, List<Split> splits, List<Split> comparison,
		TimeFormat format, SplitTimes times)
	{
		List<String> rooms = SplitNames.getRooms(start, rows.stream().map(SplitRow::getStep).collect(Collectors.toList()));
		if (rooms.isEmpty() && rows.size() <= MAX_LINES)
		{
			return List.of();
		}
		List<SplitGroup> groups = new ArrayList<>();
		int from = 0;
		while (from < rows.size())
		{
			String event = rows.get(from).getStep().getEvent();
			String room = rooms.isEmpty() ? null : rooms.get(from);
			int to = from + 1;
			while (to < rows.size() && (room != null ? room.equals(rooms.get(to))
				: rooms.isEmpty() && event != null && event.equals(rows.get(to).getStep().getEvent())))
			{
				to++;
			}
			// The event that starts the run has no split, but is the first of its kind.
			boolean withStart = room == null && from == 0 && event != null && event.equals(start);
			groups.add(build(rows, from, to, withStart, room, phase, splits, comparison, format, times));
			from = to;
		}
		return List.copyOf(groups);
	}

	private static SplitGroup build(List<SplitRow> rows, int from, int to, boolean withStart, @Nullable String room, Run.Phase phase,
		List<Split> splits, List<Split> comparison, TimeFormat format, SplitTimes times)
	{
		SplitRow first = rows.get(from);
		int finished = Math.max(0, Math.min(splits.size(), to) - from);
		boolean done = splits.size() >= to;
		boolean current = rows.subList(from, to).stream().anyMatch(SplitRow::isCurrent);
		int count = finished + (withStart && phase != Run.Phase.WAITING ? 1 : 0);
		int size = to - from + (withStart ? 1 : 0);
		if (to - from == 1)
		{
			return new SplitGroup(first.getName(), from, to, count, 1, first.getDelta(), first.getDeltaColor(), first.getTime(), done, current, false);
		}

		Integer time = getTime(done ? splits : comparison, from, to, times);
		Integer difference = finished == 0 ? null : compare(splits, comparison, from, from + finished, times);
		return new SplitGroup(room == null ? describe(first) : room, from, to, count, size, difference == null ? "" : format.delta(difference),
			difference == null ? Color.WHITE : difference <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND,
			time == null ? "-" : format.ticks(time), done, current, room != null);
	}

	/**
	 * @return whether this is one split and not a group of them
	 */
	boolean isSingle()
	{
		return size == 1;
	}

	/**
	 * @return when this began, in ticks since the start of the run, once it did
	 */
	int getStart(List<Split> splits)
	{
		return from == 0 || from > splits.size() ? 0 : splits.get(from - 1).getTicks();
	}

	/**
	 * @return how long these splits took together in a run, or null if it does not have them all
	 */
	@Nullable
	Integer timeOf(List<Split> run)
	{
		return getTime(run, from, to, SplitTimes.SEGMENT);
	}

	/**
	 * @return the time gained or lost since this began, up to its last finished split, or null if there is nothing to compare
	 */
	@Nullable
	Integer compare(List<Split> splits, List<Split> comparison)
	{
		int end = Math.min(splits.size(), to);
		return end <= from ? null : compare(splits, comparison, from, end, SplitTimes.SEGMENT);
	}

	@Nullable
	private static Integer compare(List<Split> splits, List<Split> comparison, int from, int to, SplitTimes times)
	{
		Integer mine = getTime(splits, from, to, times);
		Integer other = getTime(comparison, from, to, times);
		return mine == null || other == null ? null : Integer.valueOf(mine - other);
	}

	/**
	 * @return the time at the last of these splits, or how long they took together, or null if it is not known
	 */
	@Nullable
	private static Integer getTime(List<Split> splits, int from, int to, SplitTimes times)
	{
		if (to > splits.size() || splits.get(to - 1).isMissed())
		{
			return null;
		}
		int end = splits.get(to - 1).getTicks();
		if (times == SplitTimes.TOTAL || from == 0)
		{
			return end;
		}
		Split before = splits.get(from - 1);
		return before.isMissed() ? null : Integer.valueOf(end - before.getTicks());
	}

	/**
	 * Names a group after what the player does in it, unless they gave its first split a name of their own.
	 */
	private static String describe(SplitRow first)
	{
		if (!first.getName().equals(first.getStep().getName()))
		{
			return first.getName();
		}
		String name = first.getName().replaceFirst("^\\d+\\. ", "");
		if (name.matches("Use .+ seeds? on .+"))
		{
			return "Planting";
		}
		if (name.startsWith("Water "))
		{
			return "Watering";
		}
		return name.startsWith("Harvest ") ? "Harvesting" : name;
	}

	/**
	 * Without enough repeated events there are still too many lines for over the game, so only those around the current one
	 * are kept.
	 */
	static List<SplitGroup> aroundCurrent(List<SplitGroup> groups, Run.Phase phase)
	{
		int current = phase == Run.Phase.FINISHED ? groups.size() - 1 : 0;
		for (int i = 0; i < groups.size(); i++)
		{
			if (groups.get(i).isCurrent())
			{
				current = i;
			}
		}
		int from = Math.max(0, Math.min(current - MAX_LINES / 2, groups.size() - MAX_LINES));
		return groups.subList(from, Math.min(groups.size(), from + MAX_LINES));
	}
}
