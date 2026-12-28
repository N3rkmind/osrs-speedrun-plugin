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
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.OverlayMenuClicked;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.util.ImageUtil;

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
	private ClientToolbar clientToolbar;

	@Inject
	private SpeedrunConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private EventBus eventBus;

	@Inject
	private Gson gson;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private SplitsOverlay overlay;

	@Inject
	private EventDropsOverlay eventDropsOverlay;

	@Getter
	private final EventDrops eventDrops = new EventDrops();
	private final MoonEvents moonEvents = new MoonEvents();
	private final BossFights bossFights = new BossFights();

	private final MoonsRun run = new MoonsRun();
	private final Set<GameObject> statues = new HashSet<>();
	private final Set<Step> goldSplits = EnumSet.noneOf(Step.class);
	private Records records = new Records();

	// The splits to compare with, chosen when the run starts, so a new record is still compared with the old one.
	private List<Split> comparison = new ArrayList<>();

	@Getter
	private volatile SplitsView view = SplitsView.EMPTY;

	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		overlay.addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Reset", "Speedrun Splits", entry -> resetRun());
		overlayManager.add(overlay);
		overlayManager.add(eventDropsOverlay);

		SpeedrunPanel panel = new SpeedrunPanel(this::getView, () -> clientThread.invoke(this::resetRun), this::openSettings);
		navButton = NavigationButton.builder()
			.tooltip("Speedrun Splits")
			.icon(ImageUtil.loadImageResource(getClass(), "panel_icon.png"))
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		clientThread.invoke(this::loadRecords);
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		navButton = null;
		overlayManager.remove(overlay);
		overlayManager.remove(eventDropsOverlay);
		overlay.removeMenuEntry(MenuAction.RUNELITE_OVERLAY, "Reset", "Speedrun Splits");
		clientThread.invoke(() ->
		{
			resetRun();
			statues.clear();
			moonEvents.reset();
			bossFights.reset();
			eventDrops.clear();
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
			moonEvents.reset();
			bossFights.reset();
			resetRun();
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (Moon.ofStatue(event.getGameObject().getId()) != null)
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
		moonEvents.update(state).forEach(this::showEvent);
		MoonsRun.Event event = run.update(state);

		switch (event)
		{
			case NONE:
				break;
			case STARTED:
				goldSplits.clear();
				comparison = records.getComparison(config.comparison());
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

		if (event != MoonsRun.Event.NONE)
		{
			// The in-game speed task has its own timer. Logging it lets our start and end be checked against it.
			log.debug("Moons run {} at tick {}: {}, splits {}, game timer {}", event, run.getTicks(), state, run.getSplits(),
				client.getVarpValue(VarPlayerID.CA_PMOON_TIME));
		}
		updateView();
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		if (!event.getHitsplat().isMine() || !(event.getActor() instanceof NPC))
		{
			return;
		}

		// The game shows its boss health bar only for bosses, which avoids keeping a list of them.
		NPC npc = (NPC) event.getActor();
		if (npc.getName() != null
			&& npc.getId() == client.getVarpValue(VarPlayerID.HPBAR_HUD_NPC)
			&& bossFights.hit(npc.getName(), client.getTickCount()))
		{
			showEvent(new GameEvent(GameEvent.Category.START, npc.getName() + " fight started"));
		}
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() instanceof NPC)
		{
			bossFights.died(event.getActor().getName());
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage message)
	{
		if (message.getType() != ChatMessageType.GAMEMESSAGE && message.getType() != ChatMessageType.SPAM)
		{
			return;
		}

		GameEvent event = ChatEvents.parse(message.getMessage());
		if (event != null)
		{
			showEvent(event);
		}
	}

	private void showEvent(GameEvent event)
	{
		log.debug("Event: {}", event);
		if (isShown(event.getCategory()))
		{
			eventDrops.add(event, System.nanoTime());
		}
	}

	/**
	 * Shows an example when a color is changed, so that it can be judged without waiting for a real event.
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!event.getGroup().equals(SpeedrunConfig.GROUP))
		{
			return;
		}

		switch (event.getKey())
		{
			case "timeFormat":
			case "historySize":
				clientThread.invoke(this::updateView);
				break;
			case "comparison":
				clientThread.invoke(() ->
				{
					// A run keeps the comparison it started with.
					if (run.getPhase() == MoonsRun.Phase.WAITING)
					{
						resetRun();
					}
				});
				break;
			case "startColor":
				preview(GameEvent.Category.START, "Eclipse Moon room entered");
				break;
			case "stepColor":
				preview(GameEvent.Category.STEP, "Eclipse Moon defeated");
				break;
			case "killCountColor":
				preview(GameEvent.Category.KILL_COUNT, "+1 Moons of Peril KC");
				break;
			case "lapColor":
				preview(GameEvent.Category.LAP, "+1 Agility Course lap");
				break;
			case "collectionLogColor":
				preview(GameEvent.Category.COLLECTION_LOG, "Collection log: Example item");
				break;
		}
	}

	private void preview(GameEvent.Category category, String text)
	{
		clientThread.invoke(() ->
		{
			// Only the latest color matters while the color picker is being dragged.
			eventDrops.clear();
			eventDrops.add(new GameEvent(category, text), System.nanoTime());
		});
	}

	private void openSettings()
	{
		// The client opens a plugin's settings when the "Configure" entry of its overlay is clicked.
		eventBus.post(new OverlayMenuClicked(new OverlayMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, null, null), overlay));
	}

	Color getColor(GameEvent.Category category)
	{
		switch (category)
		{
			case START:
				return config.startColor();
			case STEP:
				return config.stepColor();
			case KILL_COUNT:
				return config.killCountColor();
			case LAP:
				return config.lapColor();
			default:
				return config.collectionLogColor();
		}
	}

	private boolean isShown(GameEvent.Category category)
	{
		switch (category)
		{
			case START:
				return config.showStarts();
			case STEP:
				return config.showSteps();
			case KILL_COUNT:
				return config.showKillCounts();
			case LAP:
				return config.showLaps();
			default:
				return config.showCollectionLog();
		}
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
		return new MoonsState(findRoom(), client.getVarbitValue(VarbitID.PMOON_BOSS_IN_COMBAT) != 0, defeated, kills);
	}

	@Nullable
	private Moon findRoom()
	{
		if (statues.isEmpty())
		{
			return null;
		}
		WorldPoint player = client.getLocalPlayer().getWorldLocation();
		return statues.stream()
			.filter(statue -> statue.getWorldLocation().distanceTo(player) <= BOSS_ROOM_RADIUS)
			.findFirst()
			.map(statue -> Moon.ofStatue(statue.getId()))
			.orElse(null);
	}

	private void saveNewSegments()
	{
		List<Split> splits = run.getSplits();
		for (int i = 0; i < splits.size(); i++)
		{
			if (records.addSegment(splits, i))
			{
				goldSplits.add(splits.get(i).getStep());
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
			String message = "Moons of Peril: " + config.timeFormat().ticks(run.getTicks()) + (newBest ? " (new personal best)" : "");
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
		}
	}

	private void resetRun()
	{
		run.reset();
		goldSplits.clear();
		comparison = records.getComparison(config.comparison());
		updateView();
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

	private void updateView()
	{
		DeltaGraph graph = DeltaGraph.build(run, comparison, goldSplits);
		view = new SplitsView(run.getPhase(), run.getTicks(), System.nanoTime(),
			SplitRows.build(run, comparison, goldSplits, config.timeFormat()), getTimerColor(graph), getPersonalBestText(),
			graph, SplitRows.previousSegment(run, comparison),
			records.getBestPossibleTime(run.getSplits(), run.getTicks(), SplitRows.remaining(run, comparison)),
			config.timeFormat(), records.getHistory(config.historySize()), records.getPersonalBest());
	}

	boolean isOverlayVisible()
	{
		return config.showOverlay() && (run.getPhase() == MoonsRun.Phase.RUNNING || !statues.isEmpty());
	}

	private Color getTimerColor(DeltaGraph graph)
	{
		if (run.getPhase() == MoonsRun.Phase.WAITING)
		{
			return Color.WHITE;
		}
		return graph.getLatestDelta() <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;
	}

	private String getPersonalBestText()
	{
		List<Split> best = records.getPersonalBest();
		return !records.hasPersonalBest() ? "-" : config.timeFormat().ticks(best.get(best.size() - 1).getTicks());
	}

	@Provides
	SpeedrunConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SpeedrunConfig.class);
	}
}
