package com.osrsspeedrun;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.inject.Provides;
import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Speedrun Splits",
	description = "Automatic LiveSplit-style timer with splits and personal bests",
	tags = {"speedrun", "timer", "splits", "livesplit", "moons", "peril"}
)
public class SpeedrunPlugin extends Plugin
{
	private static final String RECORDS_KEY = "moonsOfPerilRecords";

	// How close to an entry statue, in tiles, counts as being in its boss room.
	private static final int BOSS_ROOM_RADIUS = 12;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private SpeedrunConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private SplitsOverlay overlay;

	private final MoonsRun run = new MoonsRun();
	private final Set<GameObject> statues = new HashSet<>();
	private final Set<Moon> goldSplits = EnumSet.noneOf(Moon.class);
	private Records records = new Records();

	// The personal best as it was when the run started, so a new record is still compared with the old one.
	private List<Split> comparison = new ArrayList<>();
	private long lastTickNanos;

	@Getter
	private List<SplitRow> rows = new ArrayList<>();

	@Override
	protected void startUp()
	{
		overlay.addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Reset", "Speedrun Splits", entry -> resetRun());
		overlayManager.add(overlay);
		clientThread.invoke(this::loadRecords);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlay.removeMenuEntry(MenuAction.RUNELITE_OVERLAY, "Reset", "Speedrun Splits");
		clientThread.invoke(() ->
		{
			resetRun();
			statues.clear();
		});
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(this::loadRecords);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOADING)
		{
			statues.clear();
		}
		else if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		{
			// Time passes without game ticks here, so the time would be wrong.
			statues.clear();
			resetRun();
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (Moon.isStatue(event.getGameObject().getId()))
		{
			statues.add(event.getGameObject());
		}
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		statues.remove(event.getGameObject());
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		MoonsState state = readState();
		MoonsRun.Event event = run.update(state);
		lastTickNanos = System.nanoTime();

		switch (event)
		{
			case NONE:
				return;
			case STARTED:
				goldSplits.clear();
				comparison = records.getPersonalBest();
				break;
			case SPLIT:
				saveNewSegments();
				break;
			case FINISHED:
				saveNewSegments();
				finish();
				break;
			case CANCELLED:
				goldSplits.clear();
				break;
		}

		// The in-game speed task has its own timer. Logging it lets our start and end be checked against it.
		log.debug("Moons run {} at tick {}: {}, splits {}, game timer {}", event, run.getTicks(), state, run.getSplits(),
			client.getVarpValue(VarPlayerID.CA_PMOON_TIME));
		updateRows();
	}

	private MoonsState readState()
	{
		Set<Moon> defeated = EnumSet.noneOf(Moon.class);
		Map<Moon, Integer> kills = new EnumMap<>(Moon.class);
		for (Moon moon : Moon.values())
		{
			if (client.getVarbitValue(moon.getDefeatedVarbit()) != 0)
			{
				defeated.add(moon);
			}
			kills.put(moon, client.getVarpValue(moon.getKillsVarp()));
		}
		return new MoonsState(isInBossRoom(), client.getVarbitValue(VarbitID.PMOON_BOSS_IN_COMBAT) != 0, defeated, kills);
	}

	private boolean isInBossRoom()
	{
		if (statues.isEmpty())
		{
			return false;
		}
		WorldPoint player = client.getLocalPlayer().getWorldLocation();
		return statues.stream().anyMatch(statue -> statue.getWorldLocation().distanceTo(player) <= BOSS_ROOM_RADIUS);
	}

	private void saveNewSegments()
	{
		List<Split> splits = run.getSplits();
		for (int i = 0; i < splits.size(); i++)
		{
			if (records.addSegment(splits, i))
			{
				goldSplits.add(splits.get(i).getMoon());
			}
		}
		saveRecords();
	}

	private void finish()
	{
		boolean newBest = records.addRun(run.getSplits());
		saveRecords();

		if (config.announceFinish())
		{
			String message = "Moons of Peril: " + TimeFormat.ticks(run.getTicks()) + (newBest ? " (new personal best)" : "");
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
		}
	}

	private void resetRun()
	{
		run.reset();
		goldSplits.clear();
		comparison = records.getPersonalBest();
		updateRows();
	}

	private void loadRecords()
	{
		records = new Records();
		String json = configManager.getRSProfileConfiguration(SpeedrunConfig.GROUP, RECORDS_KEY);
		if (json != null)
		{
			try
			{
				Records saved = gson.fromJson(json, Records.class);
				if (saved != null && saved.isValid())
				{
					records = saved;
				}
			}
			catch (JsonParseException e)
			{
				log.warn("Could not read the saved Moons of Peril records", e);
			}
		}
		resetRun();
	}

	private void saveRecords()
	{
		configManager.setRSProfileConfiguration(SpeedrunConfig.GROUP, RECORDS_KEY, gson.toJson(records));
	}

	private void updateRows()
	{
		rows = SplitRows.build(run, comparison, goldSplits);
	}

	boolean isOverlayVisible()
	{
		return run.getPhase() == MoonsRun.Phase.RUNNING || !statues.isEmpty();
	}

	/**
	 * The time to display. Between two game ticks it follows the real clock, so that it moves smoothly.
	 */
	long getElapsedMillis()
	{
		long millis = (long) run.getTicks() * Constants.GAME_TICK_LENGTH;
		if (run.getPhase() == MoonsRun.Phase.RUNNING)
		{
			millis += Math.min((System.nanoTime() - lastTickNanos) / 1_000_000, Constants.GAME_TICK_LENGTH - 1);
		}
		return millis;
	}

	Color getTimerColor()
	{
		if (run.getPhase() == MoonsRun.Phase.WAITING)
		{
			return Color.WHITE;
		}
		int position = Math.min(run.getSplits().size(), Moon.values().length - 1);
		if (comparison.isEmpty())
		{
			return SplitsOverlay.AHEAD;
		}
		return run.getTicks() <= comparison.get(position).getTicks() ? SplitsOverlay.AHEAD : SplitsOverlay.BEHIND;
	}

	String getPersonalBestText()
	{
		List<Split> best = records.getPersonalBest();
		return best.isEmpty() ? "-" : TimeFormat.ticks(best.get(best.size() - 1).getTicks());
	}

	@Provides
	SpeedrunConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SpeedrunConfig.class);
	}
}
