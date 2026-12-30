package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.google.gson.Gson;
import java.util.EnumSet;
import org.junit.Test;

public class LookTest
{
	@Test
	public void turnsEachPartOnAndOff()
	{
		for (Look.Part part : Look.Part.values())
		{
			Look changed = Look.CLASSIC.toggle(part);
			for (Look.Part other : Look.Part.values())
			{
				assertEquals(part + " " + other, Look.CLASSIC.has(other) != (part == other), changed.has(other));
			}
			for (Look.Part other : Look.Part.values())
			{
				assertEquals(part + " " + other, Look.CLASSIC.has(other), changed.toggle(part).has(other));
			}
		}
	}

	@Test
	public void showsEitherGraphOrBoth()
	{
		Look both = Look.CLASSIC.toggle(Look.Part.GHOST);
		assertEquals(GraphType.BOTH, both.getGraphs());
		assertEquals(GraphType.CURVE, both.toggle(Look.Part.GAP).getGraphs());
		assertFalse(both.toggle(Look.Part.GAP).toggle(Look.Part.GHOST).getSections().contains(Section.GRAPH));
	}

	@Test
	public void keepsThePartsWhileHidden()
	{
		Look hidden = Look.CLASSIC.withHidden(true);
		assertEquals(Look.CLASSIC, hidden.withHidden(false));
		// A click on a part means that the player wants to see it.
		assertEquals(Look.CLASSIC, hidden.toggle(Look.Part.SPLITS));
		assertEquals(Look.CLASSIC.toggle(Look.Part.GHOST), hidden.toggle(Look.Part.GHOST));
		// Saved before a look could be hidden.
		assertFalse(new Gson().fromJson("{\"sections\":[\"TIMER\"],\"graphs\":\"GAP\"}", Look.class).isHidden());
	}

	@Test
	public void alwaysShowsSomething()
	{
		Look time = new Look(EnumSet.of(Section.TIMER), GraphType.GAP);
		assertEquals(time, time.toggle(Look.Part.TIMER));
		assertEquals(2, time.toggle(Look.Part.GHOST).count());
	}

	@Test
	public void startsWithTheClassicLook()
	{
		SpeedrunConfig config = new SpeedrunConfig()
		{
		};
		Look classic = Look.CLASSIC;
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
