package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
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
	public void keepsObstaclesInsteadOfTheClicksOnThem()
	{
		GameEvent stone = new GameEvent(GameEvent.Category.OBSTACLE, "Stepping stone");
		GameEvent lap = new GameEvent(GameEvent.Category.LAP, "Ape Atoll Agility lap");
		GameEvent door = GameEvent.interaction("Open", "Door");
		RecordingPanel panel = new RecordingPanel(null);
		panel.show(List.of(GameEvent.interaction("Jump", "Stepping stone"), AgilityTraining.STARTED, stone, door,
			GameEvent.interaction("Swing", "Rope"), lap));
		assertEquals(List.of(AgilityTraining.STARTED, stone, door, lap), panel.getKept());
	}

	@Test
	public void namesInteractionsWithoutTheLevel()
	{
		assertEquals("Attack Hespori", GameEvent.interaction("Attack", "Hespori  (level-284)").getName());
	}
}
