package com.osrsspeedrun;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * Which parts of the timer are shown.
 */
@Value
class Look
{
	/** The ready-made looks. The defaults in the settings match CLASSIC. */
	enum Preset
	{
		SIMPLE("Simple", "Only the time, your personal best and the current split", GraphType.GAP,
			EnumSet.of(Section.TIMER, Section.PERSONAL_BEST, Section.CURRENT_SPLIT)),
		CLASSIC("Classic", "The splits, and a graph of how far ahead or behind you are", GraphType.GAP,
			EnumSet.of(Section.TITLE, Section.SPLITS, Section.TIMER, Section.PERSONAL_BEST, Section.GRAPH, Section.PREVIOUS_SEGMENT)),
		GHOST("Ghost", "The splits, and each one against the ghost of the run you compare with", GraphType.CURVE,
			EnumSet.of(Section.TITLE, Section.SPLITS, Section.TIMER, Section.PERSONAL_BEST, Section.CURRENT_SPLIT, Section.GRAPH)),
		FULL("Full", "Everything", GraphType.BOTH, EnumSet.allOf(Section.class));

		final String displayName;
		final String description;
		final Look look;

		Preset(String displayName, String description, GraphType graphs, Set<Section> sections)
		{
			this.displayName = displayName;
			this.description = description;
			this.look = new Look(sections, graphs);
		}
	}

	Set<Section> sections;
	GraphType graphs;

	/**
	 * @return the preset that looks the same, or null if this is the player's own look
	 */
	@Nullable
	Preset getPreset()
	{
		return Arrays.stream(Preset.values()).filter(preset -> isSame(preset.look)).findFirst().orElse(null);
	}

	private boolean isSame(Look other)
	{
		// The choice of graphs does not matter while the graph is hidden.
		return sections.equals(other.sections) && (graphs == other.graphs || !sections.contains(Section.GRAPH));
	}
}
