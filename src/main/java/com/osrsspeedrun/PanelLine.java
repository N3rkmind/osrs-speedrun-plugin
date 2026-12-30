package com.osrsspeedrun;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * One line of the list in the side panel: a split, or a group of them that a click opens.
 */
@Value
class PanelLine
{
	/** The group this is, or that the split is in. Null if the splits are not grouped. */
	@Nullable
	SplitGroup group;
	/** The split, or null if this is a group. */
	@Nullable
	SplitRow row;
	/** Whether the splits of this group are listed under it. */
	boolean open;

	/**
	 * @param opened the position of the first split of the open group, or null if none is open
	 */
	static List<PanelLine> build(SplitsView view, @Nullable Integer opened)
	{
		List<PanelLine> lines = new ArrayList<>();
		if (view.getGroups().isEmpty())
		{
			view.getRows().forEach(row -> lines.add(new PanelLine(null, row, false)));
			return lines;
		}
		for (SplitGroup group : view.getGroups())
		{
			List<SplitRow> rows = view.getRows().subList(group.getFrom(), group.getTo());
			boolean open = opened != null && opened == group.getFrom();
			if (!group.isSingle())
			{
				lines.add(new PanelLine(group, null, open));
			}
			if (group.isSingle() || open)
			{
				rows.forEach(row -> lines.add(new PanelLine(group, row, false)));
			}
		}
		return lines;
	}

	boolean isGroup()
	{
		return row == null;
	}

	/**
	 * @return whether this is the same split or group, although its time may have changed since
	 */
	boolean isSame(@Nullable PanelLine other)
	{
		if (other == null || isGroup() != other.isGroup())
		{
			return false;
		}
		return isGroup() ? group.getFrom() == other.group.getFrom() : row.getStep().equals(other.row.getStep());
	}

	boolean isCurrent()
	{
		return isGroup() ? group.isCurrent() : row.isCurrent();
	}

	String getName()
	{
		return isGroup() ? group.getName() : row.getName();
	}

	/**
	 * @return how long this took on its own in a run, or null if it is not known
	 */
	@Nullable
	Integer timeOf(List<Split> run)
	{
		return isGroup() ? group.timeOf(run) : SplitHistory.timeOf(row.getStep(), run);
	}

	/**
	 * @return the time gained or lost against another run, or null if there is nothing to compare
	 */
	@Nullable
	Integer compare(List<Split> splits, List<Split> other)
	{
		if (isGroup())
		{
			return group.compare(splits, other);
		}
		Integer time = timeOf(splits);
		Integer best = timeOf(other);
		return time == null || best == null ? null : Integer.valueOf(time - best);
	}

	/**
	 * @return when this began, in ticks since the start of the run, if it is being done
	 */
	int getStart(SplitsView view)
	{
		return isGroup() ? group.getStart(view.getSplits()) : view.getSplitStart();
	}
}
