package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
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
		RecordingPanel panel = panel();
		Recording recording = new Recording();
		add(recording, stone, tree, lap, stone);
		panel.show(recording.getView());
		assertEquals(List.of(stone, tree, lap), panel.getKept());
		recording.undo();
		recording.undo();
		panel.show(recording.getView());
		assertEquals(List.of(stone, tree), panel.getKept());
		recording.clear();
		panel.show(recording.getView());
		assertEquals(List.of(), panel.getKept());
		add(recording, tree);
		panel.show(recording.getView());
		assertEquals(List.of(tree), panel.getKept());
	}

	@Test
	public void leavesAttacksOutUnlessTheyComeFirst()
	{
		GameEvent door = GameEvent.interaction("Open", "Door");
		GameEvent baboon = GameEvent.interaction("Attack", "Baboon Mage");
		RecordingPanel panel = panel();
		Recording recording = new Recording();
		add(recording, door, baboon);
		panel.show(recording.getView());
		add(recording, baboon, door);
		panel.show(recording.getView());
		assertEquals(List.of(door, door), panel.getKept());
	}

	@Test
	public void keepsTheChoicesOfAnEditedSpeedrun()
	{
		GameEvent door = GameEvent.interaction("Open", "Door");
		GameEvent chest = GameEvent.interaction("Open", "Chest");
		List<RecordedEvent> saved = List.of(new RecordedEvent(0, door, 5, 1, null, null, true, null),
			new RecordedEvent(1, door, 7, 1, null, null, false, null), new RecordedEvent(2, chest, 9, 1, null, null, true, null));
		RecordingPanel panel = panel();
		Route route = Route.custom("id", "Chest", List.of(door, chest));
		panel.clear();
		panel.edit(route, RouteOptions.DEFAULT);
		panel.show(new Recording(route, saved, true).getView());
		assertEquals(List.of(door, chest), panel.getKept());
	}

	@Test
	public void namesTheSplitThatAnEventEnds()
	{
		GameEvent door = GameEvent.interaction("Open", "Door");
		GameEvent chest = GameEvent.interaction("Open", "Chest");
		Route route = Route.custom("id", "Chest", List.of(door, chest, door));
		RecordingPanel panel = panel();
		panel.clear();
		panel.edit(route, RouteOptions.DEFAULT);
		panel.show(new Recording(route, RouteDetails.EMPTY.getLines(route), true).getView());

		List<NameField> fields = new ArrayList<>();
		findFields(panel, fields);
		assertEquals(0, fields.size());
		panel.open(1);
		findFields(panel, fields);
		assertEquals(1, fields.size());
		fields.get(0).setText(" Loot ");
		panel.open(1);
		fields.clear();
		findFields(panel, fields);
		assertEquals(0, fields.size());
		RouteDetails details = new RouteDetails(panel.getLines(), null);
		// The events stay, and so do the times.
		assertEquals(route, Route.custom("id", "Chest", RouteDetails.getKept(details.getEvents())));
		assertEquals(Arrays.asList("Loot", null), details.getSplitNames(route));
		Gson gson = new Gson();
		assertEquals(details, gson.fromJson(gson.toJson(details), RouteDetails.class));
	}

	@Test
	public void offersOtherStartsUnderTheFirstEvent()
	{
		GameEvent rock = GameEvent.interaction("Inspect", "Rock");
		GameEvent harvest = new GameEvent(GameEvent.Category.KILL_COUNT, "herbiboar harvest KC");
		RecordingPanel panel = panel();
		panel.clear();
		Recording recording = new Recording();
		add(recording, rock, harvest);
		panel.show(recording.getView());
		assertFalse(isShown(panel, "+ Another start"));
		recording.setPaused(true);
		panel.show(recording.getView());
		assertFalse(isShown(panel, "+ Another start"));
		panel.open(0);
		assertTrue(isShown(panel, "+ Another start"));
		List<NameField> fields = new ArrayList<>();
		findFields(panel, fields);
		assertEquals(1, fields.size());
		fields.get(0).setText("Trail");
		assertEquals("Trail", panel.getLines().get(0).getSplitName());
		assertTrue(isShown(panel.getFooter(), "Save"));
		assertFalse(isShown(panel, "x"));
		panel.setSize(225, 600);
		layOut(panel);
		assertTrue(findWidth(panel, "+ Another start") > 100);
		panel.addStart(rock.getAnyKey());
		panel.show(recording.getView());
		assertTrue(isShown(panel, "x"));
		assertEquals("Inspect anything", GameEvent.describeStart(rock.getAnyKey()));
	}

	@Test
	public void knowsWhetherTheStartHasAName()
	{
		Route route = Route.custom("id", "Chest", List.of(GameEvent.interaction("Open", "Door"), GameEvent.interaction("Open", "Chest")));
		assertFalse(route.hasNamedStart());
		assertTrue(route.withStartName("Way in").hasNamedStart());
		assertTrue(route.withStartName("Way in").hasSameEvents(route));
	}

	private static void findFields(Container parent, List<NameField> found)
	{
		for (Component child : parent.getComponents())
		{
			if (child.isVisible() && child instanceof NameField)
			{
				found.add((NameField) child);
			}
			else if (child.isVisible() && child instanceof Container)
			{
				findFields((Container) child, found);
			}
		}
	}

	@Test
	public void takesEventsBackOnlyWhileMakingANewSpeedrun()
	{
		GameEvent door = GameEvent.interaction("Open", "Door");
		GameEvent chest = GameEvent.interaction("Open", "Chest");
		RecordingPanel panel = panel();
		panel.clear();
		assertTrue(isShown(panel, "Undo last"));
		panel.edit(Route.custom("id", "Chest", List.of(door, chest)), RouteOptions.DEFAULT);
		assertFalse(isShown(panel, "Undo last"));
		panel.clear();
		assertTrue(isShown(panel, "Undo last"));
	}

	private static void layOut(Container parent)
	{
		parent.doLayout();
		for (Component child : parent.getComponents())
		{
			if (child instanceof Container)
			{
				layOut((Container) child);
			}
		}
	}

	private static int findWidth(Container parent, String button)
	{
		int width = 0;
		for (Component child : parent.getComponents())
		{
			boolean found = child instanceof JButton && button.equals(((JButton) child).getText());
			width = Math.max(width, found ? child.getWidth() : child instanceof Container ? findWidth((Container) child, button) : 0);
		}
		return width;
	}

	private static boolean isShown(Container parent, String button)
	{
		for (Component child : parent.getComponents())
		{
			if (child.isVisible() && (child instanceof JButton && button.equals(((JButton) child).getText())
				|| child instanceof Container && isShown((Container) child, button)))
			{
				return true;
			}
		}
		return false;
	}

	private static RecordingPanel panel()
	{
		return new RecordingPanel(null, (line, onLoaded) ->
		{
		});
	}

	private static void add(Recording recording, GameEvent... events)
	{
		for (GameEvent event : events)
		{
			recording.add(event, 0, null, null, "account");
		}
	}

	@Test
	public void namesInteractionsWithoutTheLevel()
	{
		assertEquals("Attack Hespori", GameEvent.interaction("Attack", "Hespori  (level-284)").getName());
	}
}
