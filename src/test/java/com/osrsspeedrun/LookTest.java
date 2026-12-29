package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.google.gson.Gson;
import java.util.EnumSet;
import java.util.Set;
import org.junit.Test;

public class LookTest
{
	@Test
	public void recognizesPresets()
	{
		for (Look.Preset preset : Look.Preset.values())
		{
			assertEquals(preset, preset.look.getPreset());
		}

		Set<Section> sections = EnumSet.copyOf(Look.Preset.CLASSIC.look.getSections());
		sections.remove(Section.TITLE);
		assertNull(new Look(sections, GraphType.GAP).getPreset());
	}

	@Test
	public void startsWithTheClassicLook()
	{
		SpeedrunConfig config = new SpeedrunConfig()
		{
		};
		Look classic = Look.Preset.CLASSIC.look;
		assertEquals(classic.getGraphs(), config.graphs());
		assertEquals(classic.getSections().contains(Section.TITLE), config.showTitle());
		assertEquals(classic.getSections().contains(Section.SPLITS), config.showSplits());
		assertEquals(classic.getSections().contains(Section.TIMER), config.showTimer());
		assertEquals(classic.getSections().contains(Section.PERSONAL_BEST), config.showPersonalBest());
		assertEquals(classic.getSections().contains(Section.CURRENT_SPLIT), config.showCurrentSplit());
		assertEquals(classic.getSections().contains(Section.GRAPH), config.showGraph());
		assertEquals(classic.getSections().contains(Section.PREVIOUS_SEGMENT), config.showPreviousSegment());
		assertEquals(classic.getSections().contains(Section.BEST_POSSIBLE_TIME), config.showBestPossibleTime());
		assertEquals(classic.getSections().contains(Section.SUM_OF_BEST), config.showSumOfBest());
	}

	@Test
	public void survivesSavingAndLoading()
	{
		Gson gson = new Gson();
		Look look = new Look(EnumSet.of(Section.TIMER, Section.GRAPH), GraphType.BOTH);
		assertEquals(look, gson.fromJson(gson.toJson(look), Look.class));
	}
}
