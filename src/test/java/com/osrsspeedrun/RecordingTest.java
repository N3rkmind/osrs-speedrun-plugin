package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.hiscore.HiscoreSkill;
import org.junit.Test;

public class RecordingTest
{
	private static final GameEvent DOOR = GameEvent.interaction("Open", "Door");
	private static final GameEvent CHEST = GameEvent.interaction("Open", "Chest");
	private static final GameEvent MAGE = GameEvent.interaction("Attack", "Baboon Mage (level-68)");
	private static final GameEvent BRAWLER = GameEvent.interaction("Attack", "Baboon Brawler");
	private static final GameEvent COUNT = new GameEvent(GameEvent.Category.KILL_COUNT, "Tombs of Amascut KC", "5");

	private final Recording recording = new Recording();

	@Test
	public void showsWhatThePlayerBeganRightAway()
	{
		GameEvent driftwood = GameEvent.interaction("Inspect", "Driftwood");
		recording.begin(driftwood, null);
		RecordedEvent shown = recording.getView().getLines().get(0);
		assertEquals(driftwood, shown.getEvent());

		recording.add(driftwood, 10, null, null, null);
		assertEquals(1, recording.getView().getLines().size());
		// Still the same line.
		assertEquals(shown.getNumber(), recording.getView().getLines().get(0).getNumber());

		// It never counted, as when an obstacle fails.
		recording.begin(driftwood, null);
		recording.begin(GameEvent.interaction("Inspect", "Rock"), null);
		assertEquals(2, recording.getView().getLines().size());

		recording.undo();
		recording.add(GameEvent.interaction("Inspect", "Rock"), 20, null, null, null);
		assertEquals(1, recording.getView().getLines().size());

		recording.begin(driftwood, null);
		recording.setPaused(true);
		assertEquals(2, recording.getView().getLines().size());
	}

	private void add(GameEvent event, int tick)
	{
		recording.add(event, tick, null, null, "account");
	}

	private static RouteDetails keepAll(Recording recording)
	{
		List<RecordedEvent> lines = recording.getView().getLines().stream().map(line -> line.withKept(true)).collect(Collectors.toList());
		return new RouteDetails(lines, null);
	}

	@Test
	public void groupsAttacksUntilSomethingElseHappens()
	{
		add(DOOR, 1);
		add(MAGE, 2);
		add(BRAWLER, 4);
		add(MAGE, 6);
		add(DOOR, 8);
		add(MAGE, 9);
		add(DOOR, 10);
		add(DOOR, 11);

		List<RecordedEvent> lines = recording.getView().getLines();
		assertEquals(List.of(DOOR, MAGE, BRAWLER, DOOR, MAGE, DOOR, DOOR), lines.stream().map(RecordedEvent::getEvent).collect(Collectors.toList()));
		assertEquals(2, lines.get(1).getTimes());
		assertEquals(Integer.valueOf(2), lines.get(1).getTick());
		assertEquals("Baboon Mage", MAGE.getShortName());
		assertEquals("Ice Barrage on Baboon Mage", GameEvent.interaction("Cast", "Ice Barrage -> Baboon Mage").getShortName());
	}

	@Test
	public void stopsWhileThePlayerChooses()
	{
		add(DOOR, 1);
		recording.setPaused(true);
		add(CHEST, 2);
		recording.pick(COUNT);
		recording.setPaused(false);
		add(CHEST, 3);
		assertEquals(3, recording.getView().getLines().size());
	}

	@Test
	public void saysWhenItIsFull()
	{
		for (int i = 0; i < Recording.MAX_LINES; i++)
		{
			assertFalse(recording.getView().isFull());
			add(DOOR, i);
		}
		assertTrue(recording.getView().isFull());
	}

	@Test
	public void timesTheRecordedRun()
	{
		add(DOOR, 100);
		add(CHEST, 130);
		add(COUNT, 190);
		RouteDetails details = keepAll(recording);
		Route route = Route.custom("id", "Raid", RouteDetails.getKept(details.getEvents()));
		List<Split> splits = details.getRecordedRun(route);
		assertEquals(List.of(30, 90), splits.stream().map(Split::getTicks).collect(Collectors.toList()));

		Records records = new Records();
		records.addRun(splits, Records.MAX_HISTORY);
		assertTrue(records.isValid(route));
		assertTrue(records.hasPersonalBest(route));
	}

	@Test
	public void hasNoTimeWithAnEventAddedByHandOrALogout()
	{
		add(DOOR, 100);
		recording.pick(CHEST);
		RouteDetails picked = keepAll(recording);
		assertNull(picked.getRecordedRun(Route.custom("id", "Raid", RouteDetails.getKept(picked.getEvents()))));

		recording.clear();
		add(DOOR, 100);
		recording.interrupt();
		add(CHEST, 110);
		RouteDetails interrupted = keepAll(recording);
		assertNull(interrupted.getRecordedRun(Route.custom("id", "Raid", RouteDetails.getKept(interrupted.getEvents()))));
	}

	@Test
	public void survivesSavingAndLoading()
	{
		Gson gson = new Gson();
		recording.add(DOOR, 1, Skill.AGILITY, null, "account");
		recording.add(COUNT, 2, null, ItemID.CASKET, "account");
		RouteDetails details = keepAll(recording).withMode(RaidMode.EXPERT);
		assertEquals(details, gson.fromJson(gson.toJson(details), RouteDetails.class).repair());
		assertEquals(RouteDetails.EMPTY, gson.fromJson("{\"events\":[null,{\"number\":1}]}", RouteDetails.class).repair());
		assertEquals(RouteDetails.EMPTY, gson.fromJson("{}", RouteDetails.class).repair());
	}

	@Test
	public void editsSpeedrunsMadeByEarlierVersions()
	{
		// As version 1 saved it, with the full names.
		String saved = "{\"id\":\"x\",\"name\":\"Toa\",\"startName\":\"Attack Baboon Mage\",\"startEvent\":\"INTERACTION:Attack Baboon Mage\",\"steps\":["
			+ "{\"id\":\"0:INTERACTION:Attack Baboon Brawler\",\"name\":\"Attack Baboon Brawler\",\"event\":\"INTERACTION:Attack Baboon Brawler\"},"
			+ "{\"id\":\"1:KILL_COUNT:Tombs of Amascut KC\",\"name\":\"Tombs of Amascut KC\",\"event\":\"KILL_COUNT:Tombs of Amascut KC\"}]}";
		Route route = new Gson().fromJson(saved, Route.class);
		assertTrue(route.isValid());
		List<RecordedEvent> lines = RouteDetails.EMPTY.getLines(route);
		assertEquals(3, lines.size());

		// Saving it again without a change keeps the records.
		Route again = Route.custom("x", "Toa", RouteDetails.getKept(lines));
		assertEquals(route.getSteps().stream().map(Step::getId).collect(Collectors.toList()), again.getSteps().stream().map(Step::getId).collect(Collectors.toList()));
		assertEquals(route.getStartEvent(), again.getStartEvent());
	}

	@Test
	public void namesNewVersions()
	{
		assertEquals("Toa v2", Route.nextVersion("Toa", List.of("Toa")));
		assertEquals("Toa v4", Route.nextVersion("Toa v2", List.of("Toa", "Toa v2", "Toa v3")));
	}

	@Test
	public void knowsTheRaidMode()
	{
		assertNull(RaidMode.ofLevel(0));
		assertEquals(RaidMode.ENTRY, RaidMode.ofLevel(149));
		assertEquals(RaidMode.NORMAL, RaidMode.ofLevel(150));
		assertEquals(RaidMode.NORMAL, RaidMode.ofLevel(299));
		assertEquals(RaidMode.EXPERT, RaidMode.ofLevel(300));

		assertEquals(RaidMode.NORMAL, RaidMode.ofCount(Route.custom("id", "Toa", List.of(DOOR, COUNT))));
		GameEvent expert = ChatEvents.parse("Your completed Tombs of Amascut: Expert Mode count is: 7.");
		assertNotNull(expert);
		assertEquals(RaidMode.EXPERT, RaidMode.ofCount(Route.custom("id", "Toa", List.of(DOOR, expert))));
		Route undecided = Route.custom("id", "Toa", List.of(DOOR, MAGE));
		assertNull(RaidMode.ofCount(undecided));
		assertTrue(RaidMode.isRaid(undecided));
		assertFalse(RaidMode.isRaid(Route.MOONS));
	}

	@Test
	public void findsPictures()
	{
		assertEquals(Skill.ATTACK, picture(MAGE, null, null).getSkill());
		assertEquals(Skill.MINING, picture(GameEvent.interaction("Mine", "Rocks"), Skill.MINING, null).getSkill());
		assertEquals(Integer.valueOf(385), picture(GameEvent.interaction("Take", "Shark"), null, 385).getItem());
		assertEquals(HiscoreSkill.TOMBS_OF_AMASCUT, picture(COUNT, null, null).getBoss());
		assertNull(picture(GameEvent.interaction("Talk-to", "Hans"), null, null));
	}

	private static EventPicture picture(GameEvent event, Skill skill, Integer item)
	{
		return EventPicture.find(new RecordedEvent(0, event, null, 1, skill, item, null, null));
	}

	@Test
	public void goesOnInAnotherRouteWithTheSameStart()
	{
		CustomRun wrong = new CustomRun(Route.custom("a", "Normal", List.of(DOOR, CHEST, COUNT)));
		wrong.update(DOOR);
		wrong.tick();
		wrong.tick();
		wrong.update(MAGE);
		wrong.tick();
		wrong.update(CHEST);
		wrong.tick();

		CustomRun right = new CustomRun(Route.custom("b", "Expert", List.of(DOOR, MAGE, COUNT)));
		List<Run.Event> results = new ArrayList<>();
		right.replay(List.copyOf(wrong.getPast()), wrong.getTicks(), results::add);
		assertEquals(List.of(Run.Event.STARTED, Run.Event.SPLIT, Run.Event.NONE), results);
		assertEquals(4, right.getTicks());
		assertEquals(2, right.getSplits().get(0).getTicks());
	}

	@Test
	public void doesNotStartOverWithEachAttack()
	{
		CustomRun run = new CustomRun(Route.custom("a", "Kill", List.of(MAGE, COUNT)));
		assertEquals(Run.Event.STARTED, run.update(MAGE));
		run.tick();
		assertEquals(Run.Event.NONE, run.update(MAGE));
		assertEquals(1, run.getTicks());
		run.update(DOOR);
		assertEquals(Run.Event.STARTED, run.update(MAGE));
	}

	@Test
	public void endsABossFightOfTheRecordedRunWhenTheBossDied()
	{
		add(GameEvent.interaction("Quick-Enter", "Path of Het"), 5);
		add(ChatEvents.parse("Challenge complete: Path of Het. Duration: 0:52. Total: 7:00"), 14);
		add(new GameEvent(GameEvent.Category.START, "Akkha fight started"), 15);
		add(ChatEvents.parse("Challenge complete: Akkha. Duration: 3:20. Total: 9:00"), 35);
		add(GameEvent.interaction("Begin", "Osmumten"), 40);
		add(COUNT, 60);
		List<RecordedEvent> lines = recording.getView().getLines().stream()
			.map(line -> line.withKept(!line.getEvent().getName().startsWith(ChatEvents.CHALLENGE_COMPLETE)))
			.collect(Collectors.toList());
		Route route = Route.custom("id", "Akkha", RouteDetails.getKept(lines));
		List<Split> run = new RouteDetails(lines, null).getRecordedRun(route);
		assertEquals(List.of(10, 30, 55), run.stream().map(Split::getTicks).collect(Collectors.toList()));
		assertEquals(Integer.valueOf(35), run.get(1).getLeft());
	}
}
