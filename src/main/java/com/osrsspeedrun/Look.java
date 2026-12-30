package com.osrsspeedrun;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.With;

/**
 * Which parts of the timer are shown.
 */
@Value
@AllArgsConstructor
class Look
{
	/** The one to start with. The defaults in the settings match it. */
	static final Look CLASSIC = new Look(EnumSet.of(Section.TITLE, Section.SPLITS, Section.TIMER, Section.PERSONAL_BEST, Section.GRAPH,
		Section.PREVIOUS_SEGMENT), GraphType.GAP);

	/** What the player can turn on and off: the sections, with each of the two graphs on its own. */
	@RequiredArgsConstructor
	enum Part
	{
		TITLE("Title", "The name of the speedrun", Section.TITLE, null),
		SPLITS("Splits", "The list of splits with their times", Section.SPLITS, null),
		TIMER("Time", "The time of the current run", Section.TIMER, null),
		PERSONAL_BEST("Personal best", "The time of your best run", Section.PERSONAL_BEST, null),
		CURRENT_SPLIT("Current split", "How long the current split has taken on its own", Section.CURRENT_SPLIT, null),
		PREVIOUS_SEGMENT("Last split", "The time gained or lost in the last finished split", Section.PREVIOUS_SEGMENT, null),
		GAP("Ahead/behind", "The green and red graph of how far ahead or behind you are", Section.GRAPH, GraphType.GAP),
		GHOST("Ghost", "The curve of your splits against the ghost of the run you compare with", Section.GRAPH, GraphType.CURVE),
		BEST_POSSIBLE_TIME("Best possible", "The time you get if every split left is your fastest", Section.BEST_POSSIBLE_TIME, null),
		SUM_OF_BEST("Sum of best", "The time of a run made of your fastest splits", Section.SUM_OF_BEST, null);

		final String displayName;
		final String description;
		private final Section section;
		/** Which graph this is, or null if it is none. */
		@Nullable
		private final GraphType graph;
	}

	Set<Section> sections;
	GraphType graphs;
	/** Whether nothing is shown over the game. The parts are kept for when it is again. */
	@With
	boolean hidden;

	Look(Set<Section> sections, GraphType graphs)
	{
		this(sections, graphs, false);
	}

	boolean has(Part part)
	{
		return sections.contains(part.section) && (part.graph == null || graphs == part.graph || graphs == GraphType.BOTH);
	}

	int count()
	{
		return (int) Arrays.stream(Part.values()).filter(this::has).count();
	}

	/**
	 * @return this look with the part turned on or off, or this one if nothing would be left to see. If it was hidden, it is
	 * shown again, with the part
	 */
	Look toggle(Part part)
	{
		if (hidden)
		{
			Look shown = withHidden(false);
			return has(part) ? shown : shown.toggle(part);
		}
		if (count() == 1 && has(part))
		{
			return this;
		}
		Set<Section> changed = EnumSet.noneOf(Section.class);
		changed.addAll(sections);
		if (part.graph == null)
		{
			if (!changed.remove(part.section))
			{
				changed.add(part.section);
			}
			return new Look(changed, graphs);
		}

		Part otherPart = part == Part.GAP ? Part.GHOST : Part.GAP;
		boolean other = has(otherPart);
		if (has(part))
		{
			if (!other)
			{
				changed.remove(Section.GRAPH);
			}
			return new Look(changed, other ? otherPart.graph : graphs);
		}
		changed.add(Section.GRAPH);
		return new Look(changed, other ? GraphType.BOTH : part.graph);
	}

	/**
	 * @return whether it can be used after it was read from the config
	 */
	boolean isValid()
	{
		return graphs != null && sections != null && sections.stream().allMatch(Objects::nonNull);
	}
}
