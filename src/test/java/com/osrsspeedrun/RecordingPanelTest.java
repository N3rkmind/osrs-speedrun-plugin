package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class RecordingPanelTest
{
	@Test
	public void saysWhatIsMissingUntilTheRouteCanBeSaved()
	{
		assertNotEquals("", RecordingPanel.describeMissing(0, "My run"));
		assertNotEquals("", RecordingPanel.describeMissing(1, "My run"));
		assertNotEquals("", RecordingPanel.describeMissing(2, ""));
		assertEquals("", RecordingPanel.describeMissing(2, "My run"));
	}

	@Test
	public void keepsOneLapAndTakesEventsBack()
	{
		GameEvent stone = GameEvent.interaction("Jump-to", "Stepping stone");
		GameEvent tree = GameEvent.interaction("Climb", "Tropical tree");
		GameEvent lap = new GameEvent(GameEvent.Category.LAP, "Ape Atoll Agility lap");
		RecordingPanel panel = new RecordingPanel(null);
		panel.show(List.of(stone, tree, lap, stone));
		assertEquals(List.of(stone, tree, lap), panel.getKept());
		panel.show(List.of(stone, tree));
		assertEquals(List.of(stone, tree), panel.getKept());
		panel.show(List.of());
		assertEquals(List.of(), panel.getKept());
		panel.show(List.of(tree));
		assertEquals(List.of(tree), panel.getKept());
	}

	@Test
	public void namesInteractionsWithoutTheLevel()
	{
		assertEquals("Attack Hespori", GameEvent.interaction("Attack", "Hespori  (level-284)").getName());
	}

	@Test
	public void changesOptionsOnlyWhenThePlayerDoes()
	{
		List<RouteOptions> changes = new ArrayList<>();
		OptionsPanel panel = new OptionsPanel(changes::add);
		assertEquals(RouteOptions.DEFAULT, panel.getOptions());
		RouteOptions ticks = new RouteOptions(TimeFormat.TICKS, null, ComparisonSource.AVERAGE);
		panel.show(ticks);
		assertEquals(ticks, panel.getOptions());
		assertEquals(List.of(), changes);
	}
}
