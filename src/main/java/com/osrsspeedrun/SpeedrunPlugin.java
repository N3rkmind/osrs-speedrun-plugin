package com.osrsspeedrun;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneScapeProfile;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.OverlayMenuClicked;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Speedrun Splits",
	description = "Automatic LiveSplit-style timer with splits and personal bests",
	tags = {"speedrun", "timer", "splits", "livesplit", "moons", "peril"}
)
public class SpeedrunPlugin extends Plugin
{
	private static final String MOONS_RECORDS_KEY = "moonsOfPerilRecords";
	private static final String CUSTOM_RECORDS_KEY = "customRecords_";
	private static final String CUSTOM_ROUTES_KEY = "customRoutes";
	private static final String ROUTE_DETAILS_KEY = "routeDetails_";
	private static final String ROUTE_OPTIONS_KEY = "routeOptions";
	private static final String KNOWN_EVENTS_KEY = "knownEvents";
	private static final String SET_UP_KEY = "setupDone";
	private static final String FINISH_EFFECT_KEY = "finishEffect";
	private static final String BETTER_EFFECT_KEY = "betterEffect";
	private static final String BEST_EFFECT_KEY = "bestEffect";
	private static final String OLD_ANIMATION_KEY = "finishAnimation";
	private static final String SELECTED_ROUTE_KEY = "selectedRoute";

	// A lap without a click for this many ticks is over.
	private static final int LAP_BREAK = 100;
	// Standing for this many ticks is not part of an obstacle.
	private static final int STOOD = 5;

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
	private ItemManager itemManager;

	@Inject
	private SkillIconManager skillIconManager;

	@Inject
	private SpriteManager spriteManager;

	@Getter
	private final EventDrops eventDrops = new EventDrops();
	private final MoonEvents moonEvents = new MoonEvents();
	private final BossFights bossFights = new BossFights();

	private final Interactions interactions = new Interactions();
	private int lastClickTick;
	// What the last click was on: one of these, or neither.
	private NPC clickedNpc;
	/** Whether the player stood next to it, and faced it if it is a character. */
	private boolean reachedClicked;
	private WorldArea clickedArea;
	/** The item of the inventory the player last clicked something with, or -1 if the last click was without one. */
	private int usedItem = -1;
	private int usedItemCount;
	private WorldPoint lastLocation;
	private Skill gainedSkill;
	/** The skill the interaction of this tick gave XP in, or null. */
	private Skill interactionSkill;
	/** The items the player clicked on the ground, by the event of taking them. */
	private final Map<String, Integer> clickedItems = new HashMap<>();
	private final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
	/** The usual one, or -1 while it is not known. */
	private int walkAnimation = -1;
	private int lastWalkAnimation = -1;
	private int stoodTicks;
	private final List<GameEvent> tickEvents = new ArrayList<>();

	private final MoonsRun moonsRun = new MoonsRun();
	private final List<Route> customRoutes = new ArrayList<>();
	/** What the player chose for one route only, by its id. */
	private final Map<String, RouteOptions> routeOptions = new HashMap<>();
	/** What is known about the custom routes besides their splits, by their id. Those made by earlier versions have none. */
	private final Map<String, RouteDetails> routeDetails = new HashMap<>();
	private final Map<String, Integer> personalBests = new HashMap<>();
	private Route route = Route.MOONS;

	// The run of the chosen route: moonsRun, or a CustomRun.
	private Run run = moonsRun;

	// The list a route is being made or edited with, or null.
	private Recording recording;
	/** The records as they were when the run started, as JSON. */
	private String recordsBefore;
	/** What is wrong with the run in progress, or null. */
	private String warning;
	private final KnownEvents knownEvents = new KnownEvents();
	private final HerbiboarTrail herbiboarTrail = new HerbiboarTrail();

	private final Set<GameObject> statues = new HashSet<>();
	private volatile Finish finish;
	/** That of the time of the last run, which stays longer than its celebration. */
	private Color finishColor = Color.WHITE;

	// Whether the player answered or skipped the questions of the first time.
	private volatile boolean setUp;
	/** The keys of the segments of this run that are the fastest so far. */
	private final Set<String> goldSegments = new HashSet<>();
	private Records records = new Records();

	// The splits to compare with, chosen when the run starts, so a new record is still compared with the old one.
	private List<Split> comparison = new ArrayList<>();
	private String comparisonName = "";
	private Color comparisonColor = Color.WHITE;

	@Getter
	private volatile SplitsView view = SplitsView.EMPTY;

	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		overlay.addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Reset", "Speedrun Splits", entry -> resetRun());
		overlayManager.add(overlay);

		migrateFinishAnimation();
		// The panel opens on the questions otherwise.
		loadSetUp();
		SpeedrunPanel panel = new SpeedrunPanel(new PanelController());
		navButton = NavigationButton.builder()
			.tooltip("Speedrun Splits")
			.icon(ImageUtil.loadImageResource(getClass(), "panel_icon.png"))
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				for (Skill skill : Skill.values())
				{
					xp.put(skill, client.getSkillExperience(skill));
				}
			}
			loadRoutes();
		});
	}

	@Override
	protected void shutDown()
	{
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButton = null;
		}
		overlayManager.remove(overlay);
		overlay.removeMenuEntry(MenuAction.RUNELITE_OVERLAY, "Reset", "Speedrun Splits");
		clientThread.invoke(() ->
		{
			recording = null;
			resetRun();
			statues.clear();
			forgetActivity();
			eventDrops.clear();
		});
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(this::loadRecords);
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		clientThread.invoke(this::loadRoutes);
	}

	private void forgetActivity()
	{
		moonEvents.reset();
		bossFights.reset();
		interactions.reset();
		clickedNpc = null;
		clickedArea = null;
		lastLocation = null;
		gainedSkill = null;
		clickedItems.clear();
		xp.clear();
		tickEvents.clear();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOADING)
		{
			statues.clear();
			interactions.load();
		}
		else if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		{
			// Time passes without game ticks here, so the time would be wrong.
			statues.clear();
			forgetActivity();
			herbiboarTrail.reset();
			if (recording != null)
			{
				recording.interrupt();
			}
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
		Player player = client.getLocalPlayer();
		if (player != null && herbiboarTrail.update(player.getWorldLocation().getRegionID(), client::getVarbitValue))
		{
			showEvent(HerbiboarTrail.STARTED);
		}
		updateInteractions();
		GameEvent begun = interactions.takeBegun();
		if (begun != null)
		{
			knownEvents.use(begun);
		}
		List<GameEvent> events = TickEvents.arrange(tickEvents);
		if (recording != null)
		{
			RaidMode mode = RaidMode.ofLevel(client.getVarbitValue(VarbitID.TOA_CLIENT_RAID_LEVEL));
			if (mode != null && !recording.isPaused())
			{
				recording.setMode(mode);
			}
			boolean lapEnded = events.stream().anyMatch(event -> event.getCategory() == GameEvent.Category.LAP);
			// The last obstacle ends the lap, which would be the same split twice.
			events.stream()
				.filter(event -> !lapEnded || event.getCategory() != GameEvent.Category.INTERACTION)
				.forEach(this::addToRecording);
			if (lapEnded)
			{
				recording.forgetBegun();
			}
			if (begun != null)
			{
				recording.begin(begun, clickedItems.get(begun.getKey()));
			}
		}
		else if (run instanceof CustomRun)
		{
			update((CustomRun) run, events, begun);
			checkMode();
		}
		else
		{
			handle(moonsRun.update(state));
		}
		tickEvents.clear();
		updateView();
	}

	private void update(CustomRun customRun, List<GameEvent> events, @Nullable GameEvent begun)
	{
		customRun.tick();
		for (GameEvent event : events)
		{
			Run.Event result = customRun.update(event);
			handle(result);
			if (result == Run.Event.FINISHED && customRun.startNextLap())
			{
				// The result stays under the timer of the next lap.
				goldSegments.clear();
				chooseComparison();
			}
		}
		if (begun != null)
		{
			handle(customRun.begin(begun));
		}
		if (customRun.isLap() && customRun.getPhase() == Run.Phase.RUNNING && client.getTickCount() - lastClickTick > LAP_BREAK)
		{
			// The player left the course.
			customRun.reset();
			handle(Run.Event.CANCELLED);
		}
	}

	/**
	 * Compares the raid the player is in with the one this route is for. If the player chose the wrong one of two routes
	 * with the same start, the run goes on in the right one.
	 */
	private void checkMode()
	{
		warning = null;
		RaidMode wanted = getMode(route);
		if (wanted == null || run.getPhase() != Run.Phase.RUNNING)
		{
			return;
		}
		RaidMode mode = RaidMode.ofLevel(client.getVarbitValue(VarbitID.TOA_CLIENT_RAID_LEVEL));
		if (mode == null || mode == wanted)
		{
			return;
		}
		List<Route> fitting = getRoutes().stream()
			.filter(other -> other.sharesStart(route) && getMode(other) == mode && ((CustomRun) run).canGoOnAs(other))
			.collect(Collectors.toList());
		if (fitting.size() == 1)
		{
			continueWith(fitting.get(0));
		}
		else
		{
			warning = "This is a raid in " + mode + " mode, not " + wanted;
		}
	}

	private void continueWith(Route other)
	{
		log.debug("The run of {} goes on as {}", route.getName(), other.getName());
		CustomRun before = (CustomRun) run;
		List<CustomRun.Past> past = List.copyOf(before.getPast());
		int ticks = before.getTicks();
		if (!before.getSplits().isEmpty())
		{
			// Its splits were not those of this route after all.
			records = gson.fromJson(recordsBefore, Records.class);
			saveRecords();
		}
		selectRoute(other);
		((CustomRun) run).replay(past, ticks, this::handle);
	}

	@Nullable
	private RaidMode getMode(Route route)
	{
		RaidMode fixed = RaidMode.ofCount(route);
		if (fixed != null)
		{
			return fixed;
		}
		return RaidMode.isRaid(route) ? getDetails(route).getMode() : null;
	}

	private RouteDetails getDetails(Route route)
	{
		return routeDetails.getOrDefault(route.getId(), RouteDetails.EMPTY);
	}

	private void handle(Run.Event event)
	{
		switch (event)
		{
			case NONE:
				break;
			case STARTED:
				finish = null;
				recordsBefore = gson.toJson(records);
				goldSegments.clear();
				chooseComparison();
				break;
			case SPLIT:
				saveNewSegments();
				break;
			case FINISHED:
				saveNewSegments();
				finish();
				break;
			case INCOMPLETE:
				String missed = "Missed: " + ((CustomRun) run).getMissing().get(0).getName();
				finish = new Finish(System.nanoTime(), Outcome.SLOWER, false, missed);
				finishColor = FinishPainter.getColor(finish);
				if (config.announceFinish())
				{
					String time = options().getTimeFormat(config).ticks(run.getTicks());
					client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", route.getName() + ": " + time + " (not counted, " + missed.toLowerCase(Locale.ROOT) + ")", null);
				}
				break;
			case CANCELLED:
				goldSegments.clear();
				break;
		}

		if (event != Run.Event.NONE)
		{
			log.debug("{} run {} at tick {}: splits {}", route.getName(), event, run.getTicks(), run.getSplits());
		}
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
	public void onStatChanged(StatChanged event)
	{
		// The first value of a skill is loaded at login, not gained.
		Integer before = xp.put(event.getSkill(), event.getXp());
		if (before != null && event.getXp() > before && gainedSkill != Skill.AGILITY)
		{
			gainedSkill = event.getSkill();
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		switch (event.getMenuAction())
		{
			case GAME_OBJECT_FIRST_OPTION:
			case GAME_OBJECT_SECOND_OPTION:
			case GAME_OBJECT_THIRD_OPTION:
			case GAME_OBJECT_FOURTH_OPTION:
			case GAME_OBJECT_FIFTH_OPTION:
			case WIDGET_TARGET_ON_GAME_OBJECT:
			case NPC_FIRST_OPTION:
			case NPC_SECOND_OPTION:
			case NPC_THIRD_OPTION:
			case NPC_FOURTH_OPTION:
			case NPC_FIFTH_OPTION:
			case WIDGET_TARGET_ON_NPC:
			case GROUND_ITEM_FIRST_OPTION:
			case GROUND_ITEM_SECOND_OPTION:
			case GROUND_ITEM_THIRD_OPTION:
			case GROUND_ITEM_FOURTH_OPTION:
			case GROUND_ITEM_FIFTH_OPTION:
				click(event);
				break;
			case WALK:
				interactions.walk();
				break;
		}
	}

	private void click(MenuOptionClicked event)
	{
		lastClickTick = client.getTickCount();
		String name = Text.removeTags(event.getMenuTarget()).trim();
		String target = event.getMenuOption() + name + event.getId() + ":" + event.getParam0() + ":" + event.getParam1();
		GameEvent interaction = GameEvent.interaction(event.getMenuOption(), name);
		interactions.click(target, interaction, lastClickTick);
		if (event.getMenuAction().name().contains("GROUND_ITEM"))
		{
			clickedItems.put(interaction.getKey(), event.getId());
		}
		clickedNpc = event.getMenuEntry().getNpc();
		reachedClicked = false;
		clickedArea = clickedNpc == null ? findArea(event) : null;
		Widget selected = event.getMenuAction().name().startsWith("WIDGET_TARGET") ? client.getSelectedWidget() : null;
		usedItem = selected == null ? -1 : selected.getItemId();
		usedItemCount = countUsedItem();
	}

	private int countUsedItem()
	{
		ItemContainer inventory = usedItem == -1 ? null : client.getItemContainer(InventoryID.INV);
		return inventory == null ? 0 : inventory.count(usedItem);
	}

	private WorldArea findArea(MenuOptionClicked event)
	{
		int size = 1;
		if (!event.getMenuAction().name().contains("GROUND_ITEM"))
		{
			// How the object is turned does not matter this much.
			ObjectComposition object = client.getObjectDefinition(event.getId());
			size = Math.max(object.getSizeX(), object.getSizeY());
		}
		return new WorldArea(WorldPoint.fromScene(client.getTopLevelWorldView(), event.getParam0(), event.getParam1(), 0), size, size);
	}

	private void updateInteractions()
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return;
		}
		WorldPoint location = player.getWorldLocation();
		int moved = lastLocation == null ? 0 : location.distanceTo2D(lastLocation);
		lastLocation = location;

		// Walking over a log, for example, changes how the player walks instead of playing an animation.
		int walk = player.getWalkAnimation();
		stoodTicks = moved == 0 && player.getAnimation() == -1 && walk == lastWalkAnimation ? stoodTicks + 1 : 0;
		lastWalkAnimation = walk;
		// Obstacles are crossed one tile at a time, so running or standing for a while shows the usual way to walk.
		if (player.getAnimation() == -1 && moved == 2 || stoodTicks >= STOOD)
		{
			walkAnimation = walk;
		}
		int activity = player.getAnimation();
		if (activity == -1)
		{
			// Standing with another weapon changes it too, but nothing is crossed without moving.
			activity = moved > 0 && walkAnimation != -1 && walk != walkAnimation ? walk : Interactions.NONE;
		}

		int distance = Integer.MAX_VALUE;
		if (clickedNpc != null)
		{
			int away = clickedNpc.getWorldArea().distanceTo2D(location);
			// The player may turn away again as soon as the character answers.
			reachedClicked |= player.getInteracting() == clickedNpc && away <= 1;
			distance = reachedClicked || player.getInteracting() == clickedNpc ? away : distance;
			// An attack or a spell does not need the player to come close.
			distance = activity != Interactions.NONE ? Math.min(distance, 1) : distance;
		}
		else if (clickedArea != null)
		{
			distance = clickedArea.distanceTo2D(location);
			reachedClicked |= distance <= 1;
		}
		if (reachedClicked && moved > Interactions.RUN)
		{
			// Some of them take the player elsewhere at once.
			distance = Math.min(distance, 1);
		}
		int count = countUsedItem();
		if (count < usedItemCount)
		{
			interactions.spend();
		}
		usedItemCount = count;
		GameEvent event = interactions.update(activity, moved, distance, gainedSkill, client.getTickCount());
		interactionSkill = gainedSkill;
		gainedSkill = null;
		if (event != null)
		{
			showEvent(event);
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

		if (message.getMessage().startsWith("I can't reach that"))
		{
			interactions.cancel();
		}
		GameEvent event = ChatEvents.parse(message.getMessage());
		if (event != null)
		{
			showEvent(event);
		}
	}

	private void showEvent(GameEvent event)
	{
		log.debug("Event at tick {}: {}", client.getTickCount(), event);
		tickEvents.add(event);
		if (knownEvents.add(event))
		{
			configManager.setConfiguration(SpeedrunConfig.GROUP, KNOWN_EVENTS_KEY, gson.toJson(knownEvents.getSeen()));
		}
		if (config.showEvents() && isShown(event.getCategory()))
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
			case "splitTimes":
				clientThread.invoke(this::updateView);
				break;
			case "showEvents":
				if (!config.showEvents())
				{
					clientThread.invoke(eventDrops::clear);
				}
				break;
			case FINISH_EFFECT_KEY:
				previewFinish(Outcome.SLOWER);
				break;
			case BETTER_EFFECT_KEY:
				previewFinish(Outcome.FASTER);
				break;
			case BEST_EFFECT_KEY:
				previewFinish(Outcome.BEST);
				break;
			case "historySize":
			case "comparison":
				clientThread.invoke(this::updateComparison);
				break;
			case "startColor":
				preview(GameEvent.Category.START, "Eclipse Moon room entered");
				break;
			case "stepColor":
				preview(GameEvent.Category.STEP, "Eclipse Moon defeated");
				break;
			case "killCountColor":
				preview(GameEvent.Category.KILL_COUNT, "Moons of Peril KC");
				break;
			case "lapColor":
				preview(GameEvent.Category.LAP, "Agility Course lap");
				break;
			case "collectionLogColor":
				preview(GameEvent.Category.COLLECTION_LOG, "Collection log: Example item");
				break;
			default:
				clientThread.invoke(this::updateView);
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
			case INTERACTION:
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
			case INTERACTION:
				return false;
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

	/**
	 * @return the keys of the records of all segments, in the order in which they are shown
	 */
	private List<String> getSegmentKeys()
	{
		if (run instanceof CustomRun)
		{
			return ((CustomRun) run).getSegmentKeys();
		}
		List<String> keys = new ArrayList<>();
		run.getSplits().forEach(split -> keys.add(Records.segmentKey(keys.size(), split.getStep())));
		SplitRows.remaining(run, route, comparison).forEach(step -> keys.add(Records.segmentKey(keys.size(), step.getId())));
		return keys;
	}

	/**
	 * @return a finished run with its rooms in the order of the current one, so that each is compared with itself
	 */
	private List<Split> arrange(List<Split> finished)
	{
		if (run instanceof CustomRun)
		{
			return ((CustomRun) run).getRooms().arrange(finished, ((CustomRun) run).getOrder());
		}
		List<String> order = run.getSplits().stream().map(Split::getStep).collect(Collectors.toList());
		SplitRows.remaining(run, route, comparison).forEach(step -> order.add(step.getId()));
		return MoonsRun.arrange(finished, order);
	}

	private void saveNewSegments()
	{
		List<Split> splits = run.getSplits();
		List<String> keys = getSegmentKeys();
		for (int i = 0; i < splits.size(); i++)
		{
			if (records.addSegment(splits, i, keys.get(i)))
			{
				goldSegments.add(keys.get(i));
			}
		}
		saveRecords();
	}

	private void finish()
	{
		List<Split> best = records.getPersonalBest();
		String detail = records.hasPersonalBest(route)
			? options().getTimeFormat(config).delta(run.getTicks() - best.get(best.size() - 1).getTicks()) + " vs personal best"
			: "First full run";
		if (run instanceof CustomRun && ((CustomRun) run).isLap())
		{
			// The timer already shows the next lap.
			detail = options().getTimeFormat(config).ticks(run.getTicks()) + " (" + detail + ")";
		}
		// Before this run counts in it.
		List<Split> average = records.getComparison(ComparisonSource.AVERAGE, options().getRuns(config), new Rooms(route));
		boolean newBest = records.addRun(run.getSplits(), options().getRuns(config));
		personalBests.put(route.getId(), lastTicks(records.getPersonalBest()));
		saveRecords();
		finish = new Finish(System.nanoTime(), Outcome.of(run.getTicks(), newBest, average), true, detail);
		finishColor = FinishPainter.getColor(finish);

		if (config.announceFinish())
		{
			String message = route.getName() + (route.isVerified() ? " v" + route.getVersion() : "") + ": " + options().getTimeFormat(config).ticks(run.getTicks()) + (newBest ? " (new personal best)" : "");
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
		}
	}

	/**
	 * @param shown a run as it is in the view
	 */
	private void removeRun(List<Split> shown)
	{
		records.removeRun(saved -> arrange(saved).equals(shown), new Rooms(route));
		saveRecords();
		loadRecords();
	}

	private void resetRun()
	{
		if (run.getPhase() == Run.Phase.RUNNING)
		{
			log.debug("{} run reset at tick {}", route.getName(), run.getTicks());
		}
		finish = null;
		warning = null;
		run.reset();
		goldSegments.clear();
		chooseComparison();
		updateView();
	}

	private void chooseComparison()
	{
		comparison = records.getComparison(options().getComparison(config), options().getRuns(config), new Rooms(route));
		if (run instanceof CustomRun)
		{
			((CustomRun) run).expect(comparison);
		}
		ComparisonSource source = records.getHistory(1).isEmpty() ? ComparisonSource.PERSONAL_BEST : options().getComparison(config);
		comparisonName = source.getShortName();
		comparisonColor = source == ComparisonSource.PERSONAL_BEST ? SplitsPainter.GOLD : SplitsPainter.AVERAGE;
	}

	private void loadRoutes()
	{
		if (recording != null && recording.getEdited() != null)
		{
			// The speedrun being edited may not exist here.
			recording = null;
		}
		migrateFinishAnimation();
		loadSetUp();
		loadKnownEvents();
		loadRouteOptions();
		customRoutes.clear();
		String json = configManager.getConfiguration(SpeedrunConfig.GROUP, CUSTOM_ROUTES_KEY);
		if (json != null)
		{
			try
			{
				Route[] saved = gson.fromJson(json, Route[].class);
				if (saved != null)
				{
					// The player who recorded a verified speedrun has it saved as their own too.
					Arrays.stream(saved).filter(route -> route != null && route.isValid() && !route.isVerified()).forEach(customRoutes::add);
				}
			}
			catch (JsonParseException e)
			{
				log.warn("Could not read the saved custom speedruns", e);
			}
		}

		loadRouteDetails();

		String selected = configManager.getConfiguration(SpeedrunConfig.GROUP, SELECTED_ROUTE_KEY);
		setRoute(getRoutes().stream().filter(route -> route.getId().equals(selected)).findFirst().orElse(Route.MOONS));
	}

	private void setRoute(Route route)
	{
		this.route = route;
		run = route.isCustom() ? new CustomRun(route) : moonsRun;
		loadRecords();
	}

	private void selectRoute(Route route)
	{
		configManager.setConfiguration(SpeedrunConfig.GROUP, SELECTED_ROUTE_KEY, route.getId());
		setRoute(route);
	}

	private void saveRoutes()
	{
		configManager.setConfiguration(SpeedrunConfig.GROUP, CUSTOM_ROUTES_KEY, gson.toJson(customRoutes));
	}

	private void addRoute(Route route, RouteOptions options, RouteDetails details)
	{
		setOptions(route, options);
		setDetails(route, details);
		customRoutes.add(route);
		saveRoutes();
		selectRoute(route);
	}

	private void deleteRoute(Route route)
	{
		if (customRoutes.remove(route))
		{
			saveRoutes();
			setOptions(route, RouteOptions.DEFAULT);
			setDetails(route, RouteDetails.EMPTY);
			configManager.unsetRSProfileConfiguration(SpeedrunConfig.GROUP, recordsKey(route));
			selectRoute(Route.MOONS);
		}
	}

	private void saveRecording(String name, List<RecordedEvent> lines, List<String> otherStarts, RouteOptions options)
	{
		if (recording == null)
		{
			return;
		}
		Route edited = recording.getEdited();
		List<GameEvent> kept = RouteDetails.getKept(lines);
		List<String> others = otherStarts.isEmpty() ? null : List.copyOf(otherStarts);
		String startName = lines.stream().filter(RecordedEvent::isKept).findFirst()
			.map(line -> line.getSplitName() == null ? line.getEvent().getName() : line.getSplitName()).orElse("");
		RouteDetails details = new RouteDetails(lines, recording.getMode());
		if (edited == null)
		{
			// Another account may have logged in since, and has its own records.
			boolean sameAccount = Objects.equals(recording.getAccount(), configManager.getRSProfileKey());
			recording = null;
			Route route = Route.custom(UUID.randomUUID().toString(), name, kept).withOtherStarts(others).withStartName(startName);
			addRoute(route, options, details);
			addRecordedRun(sameAccount ? details.getRecordedRun(route) : null);
			return;
		}

		boolean versioned = isVersioned(edited);
		List<Split> recorded = getDetails(edited).getRecordedRun(edited);
		boolean hasRecorded = recorded != null && records.getHistory(Records.MAX_HISTORY).contains(recorded);
		recording = null;
		Route changed = Route.custom(edited.getId(), name, kept).withOtherStarts(others).withStartName(startName);
		if (!changed.hasSameEvents(edited))
		{
			if (versioned)
			{
				Set<String> names = customRoutes.stream().map(Route::getName).collect(Collectors.toSet());
				changed = Route.custom(UUID.randomUUID().toString(), name.equals(edited.getName()) ? Route.nextVersion(name, names) : name, kept).withOtherStarts(others).withStartName(startName);
				addRoute(changed, options, details);
				addRecordedRun(hasRecorded ? details.getRecordedRun(changed) : null);
				return;
			}
			configManager.unsetRSProfileConfiguration(SpeedrunConfig.GROUP, recordsKey(edited));
		}
		else
		{
			// The same splits, so the times stay.
			hasRecorded = false;
		}
		customRoutes.set(customRoutes.indexOf(edited), changed);
		int runsKept = routeOptions.getOrDefault(edited.getId(), RouteOptions.DEFAULT).getRuns(config);
		setOptions(changed, options);
		setDetails(changed, details);
		saveRoutes();
		selectRoute(changed);
		eraseRuns(runsKept);
		addRecordedRun(hasRecorded ? details.getRecordedRun(changed) : null);
	}

	/**
	 * Makes the run the selected route was made from its first time.
	 */
	private void addRecordedRun(@Nullable List<Split> splits)
	{
		if (splits == null)
		{
			return;
		}
		for (int i = 0; i < splits.size(); i++)
		{
			// It was done in the order of the route.
			records.addSegment(splits, i, Records.getSegmentKey(splits, i, new Rooms(route)));
		}
		records.addRun(splits, options().getRuns(config));
		saveRecords();
		loadRecords();
	}

	/**
	 * @return whether the selected route has times that other splits would lose. The run it was made from is not one,
	 * because that one is known in full.
	 */
	private boolean isVersioned(Route route)
	{
		String current = configManager.getRSProfileKey();
		boolean usedByOthers = configManager.getRSProfiles().stream()
			.map(RuneScapeProfile::getKey)
			.filter(key -> !key.equals(current))
			.anyMatch(key -> configManager.getConfiguration(SpeedrunConfig.GROUP, key, recordsKey(route)) != null);
		List<List<Split>> history = records.getHistory(2);
		boolean onlyRecorded = history.size() == 1 && history.get(0).equals(getDetails(route).getRecordedRun(route));
		return usedByOthers || !history.isEmpty() && !onlyRecorded;
	}

	private void addToRecording(GameEvent event)
	{
		if (recording != null)
		{
			boolean interaction = event.getCategory() == GameEvent.Category.INTERACTION;
			recording.add(event, client.getTickCount(), interaction ? interactionSkill : null, clickedItems.get(event.getKey()),
				configManager.getRSProfileKey());
		}
	}

	private void undoRecording()
	{
		if (recording != null)
		{
			recording.undo();
			interactions.forgetUsed();
		}
	}

	private void setRecording(boolean on)
	{
		if (on && recording != null)
		{
			recording.clear();
		}
		else
		{
			recording = on ? new Recording() : null;
		}
		interactions.forgetUsed();
		resetRun();
	}

	private void editRoute()
	{
		if (!route.isVerified())
		{
			RouteDetails details = getDetails(route);
			recording = new Recording(route, details.getLines(route), isVersioned(route));
			recording.setMode(details.getMode());
			resetRun();
		}
	}

	private static String recordsKey(Route route)
	{
		return route.isCustom() ? CUSTOM_RECORDS_KEY + route.getId() : MOONS_RECORDS_KEY;
	}

	private void loadRecords()
	{
		records = readRecords(route);
		personalBests.clear();
		for (Route each : getRoutes())
		{
			Records saved = each.equals(route) ? records : readRecords(each);
			if (saved.hasPersonalBest(each))
			{
				personalBests.put(each.getId(), lastTicks(saved.getPersonalBest()));
			}
		}
		resetRun();
	}

	private static int lastTicks(List<Split> splits)
	{
		return splits.get(splits.size() - 1).getTicks();
	}

	private Records readRecords(Route route)
	{
		String json = configManager.getRSProfileConfiguration(SpeedrunConfig.GROUP, recordsKey(route));
		if (json != null)
		{
			try
			{
				Records saved = gson.fromJson(json, Records.class);
				if (saved != null)
				{
					// First, because the times of an earlier version may not fit the steps of this one.
					saved.update(route.getVersion());
					if (saved.isValid(route))
					{
						return saved;
					}
				}
			}
			catch (JsonParseException e)
			{
				log.warn("Could not read the saved records of {}", route.getName(), e);
			}
		}
		Records none = new Records();
		none.update(route.getVersion());
		return none;
	}

	private void saveRecords()
	{
		configManager.setRSProfileConfiguration(SpeedrunConfig.GROUP, recordsKey(route), gson.toJson(records));
	}

	/**
	 * @return the look of the selected speedrun, or the one of the settings if it has none or the player wants no other
	 */
	private Look getLook()
	{
		Look own = options().getLook();
		return own != null && config.ownLooks() ? own.withHidden(own.isHidden() || !config.showOverlay()) : getPluginLook();
	}

	private Look getPluginLook()
	{
		Set<Section> sections = EnumSet.noneOf(Section.class);
		addIf(sections, Section.TITLE, config.showTitle());
		addIf(sections, Section.SPLITS, config.showSplits());
		addIf(sections, Section.TIMER, config.showTimer());
		addIf(sections, Section.PERSONAL_BEST, config.showPersonalBest());
		addIf(sections, Section.CURRENT_SPLIT, config.showCurrentSplit());
		addIf(sections, Section.GRAPH, config.showGraph());
		addIf(sections, Section.PREVIOUS_SEGMENT, config.showPreviousSegment());
		addIf(sections, Section.BEST_POSSIBLE_TIME, config.showBestPossibleTime());
		addIf(sections, Section.SUM_OF_BEST, config.showSumOfBest());
		return new Look(sections, config.graphs(), !config.showOverlay());
	}

	private static void addIf(Set<Section> sections, Section section, boolean shown)
	{
		if (shown)
		{
			sections.add(section);
		}
	}

	private void setLook(Look look)
	{
		Set<Section> sections = look.getSections();
		setShown("showOverlay", !look.isHidden());
		setShown("showTitle", sections.contains(Section.TITLE));
		setShown("showSplits", sections.contains(Section.SPLITS));
		setShown("showTimer", sections.contains(Section.TIMER));
		setShown("showPersonalBest", sections.contains(Section.PERSONAL_BEST));
		setShown("showCurrentSplit", sections.contains(Section.CURRENT_SPLIT));
		setShown("showGraph", sections.contains(Section.GRAPH));
		setShown("showPreviousSegment", sections.contains(Section.PREVIOUS_SEGMENT));
		setShown("showBestPossibleTime", sections.contains(Section.BEST_POSSIBLE_TIME));
		setShown("showSumOfBest", sections.contains(Section.SUM_OF_BEST));
		configManager.setConfiguration(SpeedrunConfig.GROUP, "graphs", look.getGraphs());
		updateView();
	}

	private void setShown(String key, boolean shown)
	{
		configManager.setConfiguration(SpeedrunConfig.GROUP, key, shown);
	}

	private void loadKnownEvents()
	{
		GameEvent[] saved = null;
		String json = configManager.getConfiguration(SpeedrunConfig.GROUP, KNOWN_EVENTS_KEY);
		if (json != null)
		{
			try
			{
				saved = gson.fromJson(json, GameEvent[].class);
			}
			catch (JsonParseException e)
			{
				log.warn("Could not read the saved events", e);
			}
		}
		knownEvents.load(saved == null ? List.of() : Arrays.asList(saved));
	}

	private void loadRouteOptions()
	{
		routeOptions.clear();
		String json = configManager.getConfiguration(SpeedrunConfig.GROUP, ROUTE_OPTIONS_KEY);
		if (json != null)
		{
			try
			{
				Map<String, RouteOptions> saved = gson.fromJson(json, new TypeToken<Map<String, RouteOptions>>()
				{
				}.getType());
				if (saved != null)
				{
					saved.values().removeIf(Objects::isNull);
					saved.replaceAll((id, options) -> options.getLook() == null || options.getLook().isValid() ? options : options.withLook(null));
					routeOptions.putAll(saved);
				}
			}
			catch (JsonParseException e)
			{
				log.warn("Could not read the saved options", e);
			}
		}
	}

	private void loadRouteDetails()
	{
		routeDetails.clear();
		for (Route route : customRoutes)
		{
			String json = configManager.getConfiguration(SpeedrunConfig.GROUP, ROUTE_DETAILS_KEY + route.getId());
			if (json == null)
			{
				continue;
			}
			try
			{
				RouteDetails saved = gson.fromJson(json, RouteDetails.class);
				if (saved != null)
				{
					routeDetails.put(route.getId(), saved.repair());
				}
			}
			catch (JsonParseException e)
			{
				log.warn("Could not read how {} was made", route.getName(), e);
			}
		}
	}

	private void setDetails(Route route, RouteDetails details)
	{
		String key = ROUTE_DETAILS_KEY + route.getId();
		if (details.equals(RouteDetails.EMPTY))
		{
			routeDetails.remove(route.getId());
			configManager.unsetConfiguration(SpeedrunConfig.GROUP, key);
		}
		else
		{
			routeDetails.put(route.getId(), details);
			configManager.setConfiguration(SpeedrunConfig.GROUP, key, gson.toJson(details));
		}
	}

	/**
	 * Erases the runs of the selected route that are too many, if the player just chose to keep fewer. Any other change
	 * leaves them until the next run.
	 *
	 * @param before how many were kept
	 */
	private void eraseRuns(int before)
	{
		int now = options().getRuns(config);
		if (now < before && records.keepLast(now))
		{
			saveRecords();
			updateView();
		}
	}

	private RouteOptions options()
	{
		return routeOptions.getOrDefault(route.getId(), RouteOptions.DEFAULT);
	}

	private void setOptions(Route changed, RouteOptions options)
	{
		if (options.equals(RouteOptions.DEFAULT))
		{
			routeOptions.remove(changed.getId());
		}
		else
		{
			routeOptions.put(changed.getId(), options);
		}
		configManager.setConfiguration(SpeedrunConfig.GROUP, ROUTE_OPTIONS_KEY, gson.toJson(routeOptions));
	}

	private Map<String, String> describePersonalBests()
	{
		Map<String, String> texts = new HashMap<>();
		personalBests.forEach((id, ticks) ->
			texts.put(id, routeOptions.getOrDefault(id, RouteOptions.DEFAULT).getTimeFormat(config).ticks(ticks)));
		return Map.copyOf(texts);
	}

	private void updateComparison()
	{
		// A run keeps the comparison it started with.
		if (run.getPhase() == Run.Phase.WAITING)
		{
			resetRun();
		}
		else
		{
			updateView();
		}
	}

	private void previewFinish(Outcome outcome)
	{
		clientThread.invoke(() ->
		{
			if (FinishEffect.of(config, outcome) != FinishEffect.NONE && run.getPhase() != Run.Phase.RUNNING)
			{
				finish = new Finish(System.nanoTime(), outcome, true, "Example");
			}
		});
	}

	/** One setting turned all animations off in the first version. */
	private void migrateFinishAnimation()
	{
		String saved = configManager.getConfiguration(SpeedrunConfig.GROUP, OLD_ANIMATION_KEY);
		if (saved == null)
		{
			return;
		}
		if (!Boolean.parseBoolean(saved))
		{
			configManager.setConfiguration(SpeedrunConfig.GROUP, FINISH_EFFECT_KEY, FinishEffect.NONE);
			configManager.setConfiguration(SpeedrunConfig.GROUP, BETTER_EFFECT_KEY, FinishEffect.NONE);
			configManager.setConfiguration(SpeedrunConfig.GROUP, BEST_EFFECT_KEY, FinishEffect.NONE);
		}
		configManager.unsetConfiguration(SpeedrunConfig.GROUP, OLD_ANIMATION_KEY);
	}

	private void loadSetUp()
	{
		setUp = Boolean.parseBoolean(configManager.getConfiguration(SpeedrunConfig.GROUP, SET_UP_KEY));
	}

	private void updateView()
	{
		List<Split> comparison = arrange(this.comparison);
		List<String> segments = getSegmentKeys();
		// The step of a split can still change after the death of a boss, when the player enters another path than expected.
		Set<String> goldSplits = IntStream.range(0, run.getSplits().size())
			.filter(i -> goldSegments.contains(segments.get(i)))
			.mapToObj(i -> run.getSplits().get(i).getStep())
			.collect(Collectors.toSet());
		DeltaGraph graph = DeltaGraph.build(run, comparison, goldSplits);
		Look pluginLook = getPluginLook();
		List<SplitRow> rows = SplitRows.build(run, route, comparison, goldSplits, options().getTimeFormat(config), options().getSplitTimes(config),
			getDetails(route).getSplitNames(route));
		List<Split> splits = run.getSplits();
		int splitStart = splits.isEmpty() ? 0 : splits.get(splits.size() - 1).getTicks();
		List<List<Split>> history = records.getHistory(options().getRuns(config)).stream().map(this::arrange).collect(Collectors.toList());
		view = new SplitsView(route, getRoutes(), describePersonalBests(), recording == null ? null : recording.getView(), getMode(route), warning,
			getRoutes().stream().anyMatch(other -> !other.equals(route) && other.sharesStart(route)), RaidMode.ofCount(route), run.getPhase(), run.getTicks(), System.nanoTime(),
			rows, SplitGroup.build(rows, run instanceof CustomRun ? ((CustomRun) run).getStartKey() : null, run.getPhase(), splits, comparison, options().getTimeFormat(config), options().getSplitTimes(config)),
			List.copyOf(splits), List.copyOf(comparison), comparisonName, comparisonColor, getLook(), splitStart, SplitRows.currentSegment(run, comparison), getTimerColor(graph), getPersonalBestText(),
			graph, SplitRows.previousSegment(run, comparison),
			records.getBestPossibleTime(run.getSplits(), run.getTicks(), segments.subList(splits.size(), segments.size())),
			records.getSumOfBest(segments), options().getTimeFormat(config), List.copyOf(history), arrange(records.getPersonalBest()), config.openCurrentSplit(), options(), RouteOptions.DEFAULT.resolve(config, pluginLook), List.copyOf(records.getOutdated()));
	}

	boolean isOverlayVisible()
	{
		if (getLook().isHidden())
		{
			return false;
		}
		return run.getPhase() == Run.Phase.RUNNING || getFinish() != null || !route.isCustom() && !statues.isEmpty();
	}

	/**
	 * @return the end of the last run while it is still shown over the game, or null
	 */
	@Nullable
	Finish getFinish()
	{
		Finish last = finish;
		return last != null && last.getAgeMillis() < config.finishSeconds() * 1000L ? last : null;
	}

	private List<Route> getRoutes()
	{
		List<Route> routes = new ArrayList<>(Route.VERIFIED);
		routes.addAll(customRoutes);
		return List.copyOf(routes);
	}

	private Color getTimerColor(DeltaGraph graph)
	{
		if (run.getPhase() == Run.Phase.WAITING)
		{
			return Color.WHITE;
		}
		if (run.getPhase() == Run.Phase.FINISHED)
		{
			return finishColor;
		}
		return graph.getLatestDelta() <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;
	}

	private String getPersonalBestText()
	{
		List<Split> best = records.getPersonalBest();
		return !records.hasPersonalBest(route) ? "-" : options().getTimeFormat(config).ticks(best.get(best.size() - 1).getTicks());
	}

	@Provides
	SpeedrunConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SpeedrunConfig.class);
	}

	/**
	 * Passes the clicks in the side panel on to the client thread.
	 */
	private class PanelController implements SpeedrunPanel.Controller
	{
		@Override
		public SplitsView getView()
		{
			return view;
		}

		@Override
		public void reset()
		{
			clientThread.invoke(SpeedrunPlugin.this::resetRun);
		}

		@Override
		public void openSettings()
		{
			SpeedrunPlugin.this.openSettings();
		}

		@Override
		public void setLook(Look look)
		{
			clientThread.invoke(() -> SpeedrunPlugin.this.setLook(look));
		}

		@Override
		public boolean hasOwnLooks()
		{
			return config.ownLooks();
		}

		@Override
		public void setOwnLooks(boolean ownLooks)
		{
			clientThread.invoke(() -> configManager.setConfiguration(SpeedrunConfig.GROUP, "ownLooks", ownLooks));
		}

		@Override
		public boolean isSetUp()
		{
			return setUp;
		}

		@Override
		public void finishSetUp()
		{
			// At once, because the panel asks again before the client thread gets to it.
			setUp = true;
			clientThread.invoke(() -> configManager.setConfiguration(SpeedrunConfig.GROUP, SET_UP_KEY, true));
		}

		@Override
		public void setDefaults(RouteOptions defaults)
		{
			clientThread.invoke(() ->
			{
				setDefault("timeFormat", defaults.getTimeFormat());
				setDefault("splitTimes", defaults.getSplitTimes());
				setDefault("comparison", defaults.getComparison());
			});
		}

		private void setDefault(String key, @Nullable Enum<?> value)
		{
			if (value != null)
			{
				configManager.setConfiguration(SpeedrunConfig.GROUP, key, value.name());
			}
		}

		@Override
		public FinishEffect getFinishEffect(Outcome outcome)
		{
			return FinishEffect.of(config, outcome);
		}

		@Override
		public void setFinishEffect(Outcome outcome, FinishEffect effect)
		{
			String key = outcome == Outcome.BEST ? BEST_EFFECT_KEY : outcome == Outcome.FASTER ? BETTER_EFFECT_KEY : FINISH_EFFECT_KEY;
			clientThread.invoke(() -> configManager.setConfiguration(SpeedrunConfig.GROUP, key, effect));
		}

		@Override
		public void select(Route route)
		{
			clientThread.invoke(() -> selectRoute(route));
		}

		@Override
		public void delete(Route route)
		{
			clientThread.invoke(() -> deleteRoute(route));
		}

		@Override
		public void removeRun(List<Split> run)
		{
			clientThread.invoke(() -> SpeedrunPlugin.this.removeRun(run));
		}

		@Override
		public void setRecording(boolean on)
		{
			clientThread.invoke(() ->
			{
				SpeedrunPlugin.this.setRecording(on);
				updateView();
			});
		}

		@Override
		public void edit()
		{
			clientThread.invoke(() ->
			{
				editRoute();
				updateView();
			});
		}

		@Override
		public void setRecordingPaused(boolean paused)
		{
			clientThread.invoke(() ->
			{
				if (recording != null)
				{
					recording.setPaused(paused);
				}
				updateView();
			});
		}

		@Override
		public List<GameEvent> getSeenEvents()
		{
			return knownEvents.getSeen();
		}

		@Override
		public List<GameEvent> getUsedEvents()
		{
			return knownEvents.getUsed();
		}

		@Override
		public void addToRecording(GameEvent event)
		{
			clientThread.invoke(() ->
			{
				if (recording != null)
				{
					recording.pick(event);
				}
				updateView();
			});
		}

		@Override
		public void undoRecording()
		{
			clientThread.invoke(() ->
			{
				SpeedrunPlugin.this.undoRecording();
				updateView();
			});
		}

		@Override
		public void loadPicture(Route route, Consumer<BufferedImage> onLoaded)
		{
			String own = RoutePictures.findOwn(route);
			HiscoreSkill skill = RoutePictures.find(route);
			if (own != null || skill == null)
			{
				onLoaded.accept(ImageUtil.loadImageResource(SpeedrunPlugin.class, own == null ? "panel_icon.png" : own));
				return;
			}
			spriteManager.getSpriteAsync(skill.getSpriteId(), 0, (Consumer<BufferedImage>) picture ->
				SwingUtilities.invokeLater(() -> onLoaded.accept(picture)));
		}

		@Override
		public void save(String name, List<RecordedEvent> lines, List<String> otherStarts, RouteOptions options)
		{
			clientThread.invoke(() ->
			{
				saveRecording(name, lines, otherStarts, options);
				updateView();
			});
		}

		@Override
		public void setMode(@Nullable RaidMode mode)
		{
			clientThread.invoke(() ->
			{
				setDetails(route, getDetails(route).withMode(mode));
				updateView();
			});
		}

		@Override
		public void loadIcon(RecordedEvent line, Consumer<BufferedImage> onLoaded)
		{
			EventPicture picture = EventPicture.find(line);
			if (picture == null)
			{
				return;
			}
			if (picture.getSkill() != null)
			{
				onLoaded.accept(skillIconManager.getSkillImage(picture.getSkill(), true));
			}
			else if (picture.getItem() != null)
			{
				AsyncBufferedImage image = itemManager.getImage(picture.getItem());
				onLoaded.accept(image);
				image.onLoaded(() -> SwingUtilities.invokeLater(() -> onLoaded.accept(image)));
			}
			else
			{
				spriteManager.getSpriteAsync(picture.getBoss().getSpriteId(), 0, (Consumer<BufferedImage>) sprite ->
					SwingUtilities.invokeLater(() -> onLoaded.accept(sprite)));
			}
		}

		@Override
		public void setOptions(RouteOptions options)
		{
			clientThread.invoke(() ->
			{
				Look look = options.getLook();
				if (look != null && !look.equals(options().getLook()) && !look.isHidden())
				{
					// Hidden for all speedruns until now, but the player wants to see this one.
					setShown("showOverlay", true);
				}
				int kept = options().getRuns(config);
				SpeedrunPlugin.this.setOptions(route, options);
				eraseRuns(kept);
				updateComparison();
			});
		}
	}
}
