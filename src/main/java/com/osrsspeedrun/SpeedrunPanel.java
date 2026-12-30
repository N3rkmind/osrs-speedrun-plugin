package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import lombok.AccessLevel;
import lombok.Getter;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The sidebar panel. It opens on a home page where a speedrun is chosen, which leads to its timer.
 */
class SpeedrunPanel extends PluginPanel
{
	/**
	 * What the panel shows and what its buttons do. Called on the Swing thread.
	 */
	interface Controller
	{
		SplitsView getView();

		void reset();

		void openSettings();

		/** Changes the look of the settings. */
		void setLook(Look look);

		/** Whether a speedrun can have another look than the one of the settings. */
		boolean hasOwnLooks();

		void setOwnLooks(boolean ownLooks);

		/** Whether the player answered or skipped the questions of the first time. */
		boolean isSetUp();

		void finishSetUp();

		/** Changes the settings of the plugin that are not null in here. */
		void setDefaults(RouteOptions defaults);

		FinishEffect getFinishEffect(Outcome outcome);

		void setFinishEffect(Outcome outcome, FinishEffect effect);

		void select(Route route);

		void delete(Route route);

		/** Takes back a finished run of the selected route, given as it is in the history of the view. */
		void removeRun(List<Split> run);

		/** Starts the making of a new route from nothing, or ends it. */
		void setRecording(boolean on);

		/** Opens the list the selected route was made with. */
		void edit();

		/** Stops adding what the player does to the recording, or goes on with it. */
		void setRecordingPaused(boolean paused);

		/** The events that happened before, outside of the Moons of Peril. */
		List<GameEvent> getSeenEvents();

		/** What the player used since the game was opened, the latest first. */
		List<GameEvent> getUsedEvents();

		/** Adds an event to the recording as if it had just happened. */
		void addToRecording(GameEvent event);

		/** Takes the last event of the recording back. */
		void undoRecording();

		/** Saves the recording as a route made of the lines that are kept, the first of which starts the timer. */
		void save(String name, List<RecordedEvent> lines, List<String> otherStarts, RouteOptions options);

		/** Changes the raid mode of the selected route, or lets it be any if it is null. */
		void setMode(@Nullable RaidMode mode);

		/** Finds the game's icon for an event. It is passed on later, or never if there is none. */
		void loadIcon(RecordedEvent line, Consumer<BufferedImage> onLoaded);

		/** Changes the options of the selected route. */
		void setOptions(RouteOptions options);

		/** Finds a picture for a route. It is passed on later, or never if there is none. */
		void loadPicture(Route route, Consumer<BufferedImage> onLoaded);
	}

	private static final int REFRESH_MILLIS = 50;
	private static final int BUTTON_GAP = 5;

	private final Controller controller;
	private final HomePage home;
	private final SetupPage setup;
	private final JPanel timer = new JPanel(new BorderLayout(0, 8));
	private final SettingsPage settings;
	private final RecordingPanel recordingPanel;

	private final FocusView focus = new FocusView(this::confirmRemove);
	private final JLabel status = new JLabel();
	private final PageHeader timerHeader = new PageHeader("", this::openHome);
	/** The settings of the speedrun shown. */
	@Getter(AccessLevel.PACKAGE)
	private final OptionTiles options;
	private final OutdatedTimes outdated = new OutdatedTimes();
	private final JComboBox<RaidMode> mode = createModeChoice();
	private final JPanel modeRow = createModeRow(mode);
	private boolean showingMode;
	private final JButton edit = Stone.button("Edit speedrun", this::edit);
	private final JButton reset = Stone.redButton("Stop run", this::stopOrReset);
	private final JButton delete = Stone.button("Delete this speedrun", this::confirmDelete);
	private final JButton removeLast = Stone.button("Remove last time", this::confirmRemoveLast);
	/** What can be done with the speedrun of the timer page. It stays at the bottom while the page scrolls. */
	private final JPanel actions = new JPanel(new GridBagLayout());
	private final Timer refresh = new Timer(REFRESH_MILLIS, e -> refresh());

	private JPanel page;
	private Run.Phase lastPhase = Run.Phase.WAITING;

	SpeedrunPanel(Controller controller)
	{
		this.controller = controller;
		setLayout(new BorderLayout());
		setBackground(Stone.BACKGROUND);
		// The part below the panel when it is shorter than the window.
		getScrollPane().getViewport().getView().setBackground(Stone.BACKGROUND);

		settings = new SettingsPage(controller, this::openHome, this::openSetup);
		home = new HomePage(controller, () ->
		{
			settings.close();
			open(settings);
		}, () ->
		{
			getOptions().close();
			open(timer);
		});
		setup = new SetupPage(controller, this::finishSetUp);
		recordingPanel = new RecordingPanel(controller, controller::loadIcon);
		options = new OptionTiles(controller::setOptions, look ->
		{
			if (controller.hasOwnLooks())
			{
				controller.setOptions(controller.getView().getOptions().withLook(look));
			}
			else
			{
				// Its own look would not be seen now.
				controller.setLook(look);
			}
		});
		buildTimer();
		open(home);
		refresh();
	}

	private void buildTimer()
	{
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(Stone.DIMMED);

		JPanel footer = new JPanel(new BorderLayout(0, 8));
		footer.setOpaque(false);
		footer.add(status, BorderLayout.NORTH);
		footer.add(reset, BorderLayout.CENTER);
		JPanel choices = new JPanel(new DynamicGridLayout(0, 1, 0, 8));
		choices.setOpaque(false);
		modeRow.setVisible(false);
		mode.setToolTipText("Speedruns with the same start are told apart by it.");
		mode.addActionListener(e ->
		{
			if (!showingMode)
			{
				controller.setMode((RaidMode) mode.getSelectedItem());
			}
		});
		choices.add(outdated);
		choices.add(options);
		choices.add(modeRow);
		footer.add(choices, BorderLayout.SOUTH);

		actions.setBackground(Stone.BACKGROUND);
		actions.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Stone.GROOVE),
			BorderFactory.createEmptyBorder(BORDER_OFFSET - BUTTON_GAP, BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET)));
		// Unlike a grid, this leaves no room for the buttons that are hidden.
		GridBagConstraints line = new GridBagConstraints();
		line.gridx = 0;
		line.weightx = 1;
		line.fill = GridBagConstraints.HORIZONTAL;
		line.insets = new Insets(BUTTON_GAP, 0, 0, 0);
		actions.add(edit, line);
		actions.add(removeLast, line);
		actions.add(delete, line);
		JPanel recordingFooter = recordingPanel.getFooter();
		recordingFooter.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Stone.GROOVE),
			BorderFactory.createEmptyBorder(BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET)));
		// Only one of them is shown at a time.
		JPanel bottom = new JPanel(new BorderLayout());
		bottom.setBackground(Stone.BACKGROUND);
		// The client makes its whole window as tall as the smallest size of the panel.
		bottom.setMinimumSize(new Dimension());
		bottom.add(actions, BorderLayout.NORTH);
		bottom.add(recordingFooter, BorderLayout.SOUTH);
		getWrappedPanel().add(bottom, BorderLayout.SOUTH);

		timer.setOpaque(false);
		timer.add(timerHeader, BorderLayout.NORTH);
		timer.add(focus, BorderLayout.CENTER);
		timer.add(footer, BorderLayout.SOUTH);
	}

	private static JComboBox<RaidMode> createModeChoice()
	{
		JComboBox<RaidMode> choice = new JComboBox<>();
		choice.addItem(null);
		for (RaidMode value : RaidMode.values())
		{
			choice.addItem(value);
		}
		choice.setFont(FontManager.getRunescapeSmallFont());
		choice.setBackground(Stone.GROOVE);
		choice.setForeground(Color.WHITE);
		choice.setFocusable(false);
		choice.setRenderer(new DefaultListCellRenderer()
		{
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused)
			{
				return super.getListCellRendererComponent(list, value == null ? "Any mode" : value, index, selected, focused);
			}
		});
		choice.setPreferredSize(new Dimension(120, choice.getPreferredSize().height));
		return choice;
	}

	private static JPanel createModeRow(JComboBox<RaidMode> choice)
	{
		JLabel label = new JLabel("Raid mode");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(Stone.DIMMED);
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setOpaque(false);
		row.add(label, BorderLayout.CENTER);
		row.add(choice, BorderLayout.EAST);
		return row;
	}

	private void openSetup()
	{
		setup.start();
		open(setup);
	}

	private void finishSetUp()
	{
		controller.finishSetUp();
		openHome();
	}

	private void openHome()
	{
		open(home);
	}

	private void open(JPanel next)
	{
		if (page == next)
		{
			return;
		}
		if (page != null)
		{
			remove(page);
		}
		page = next;
		add(page, BorderLayout.CENTER);
		showActions();
		revalidate();
		repaint();
	}

	private void showActions()
	{
		recordingPanel.getFooter().setVisible(page == recordingPanel);
		actions.setVisible(page == timer && Arrays.stream(actions.getComponents()).anyMatch(Component::isVisible));
	}

	private void stopOrReset()
	{
		controller.reset();
	}

	private void edit()
	{
		controller.edit();
	}

	private void confirmRemoveLast()
	{
		List<List<Split>> history = controller.getView().getHistory();
		if (!history.isEmpty())
		{
			confirmRemove(history.get(history.size() - 1));
		}
	}

	private void confirmRemove(List<Split> run)
	{
		SplitsView view = controller.getView();
		String time = view.getFormat().ticks(run.get(run.size() - 1).getTicks());
		String best = run.equals(view.getPersonalBestSplits()) ? "\nIt is your personal best." : "";
		int answer = JOptionPane.showConfirmDialog(this, "Remove the run of " + time + "?" + best,
			"Remove a run", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		// Another speedrun can have been chosen meanwhile, or a run started.
		SplitsView now = controller.getView();
		if (answer == JOptionPane.YES_OPTION && now.getRoute().equals(view.getRoute()) && FocusView.canRemove(now))
		{
			controller.removeRun(run);
		}
	}

	private void confirmDelete()
	{
		Route route = controller.getView().getRoute();
		int answer = JOptionPane.showConfirmDialog(this, "Delete \"" + route.getName() + "\" and its records?",
			"Delete speedrun", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		if (answer == JOptionPane.YES_OPTION)
		{
			controller.delete(route);
			openHome();
		}
	}

	@Override
	public void onActivate()
	{
		refresh();
		refresh.start();
	}

	@Override
	public void onDeactivate()
	{
		refresh.stop();
	}

	private void refresh()
	{
		SplitsView current = controller.getView();
		choosePage(current);
		home.show(current);
		setup.show(current);
		settings.show(current);
		options.showLook(current.getOptions().orElse(current.getPluginOptions()).withLook(current.getLook()),
			current.getRoute().getName(), ExampleRun.getNames(current));
		options.setFinished(current.getHistory().size());
		options.setLookShared(!controller.hasOwnLooks());
		timerHeader.setTitle(current.getRoute().getName());
		timerHeader.setVerified(current.getRoute().isVerified(), current.getRoute().getVersion());
		focus.show(current);
		options.show(current.getOptions(), current.getPluginOptions());
		outdated.show(current.getOutdated(), current.getFormat());
		status.setText(describe(current));
		reset.setText(current.getPhase() == Run.Phase.RUNNING ? "Stop run" : "Reset run");
		reset.setVisible(current.getPhase() != Run.Phase.WAITING);
		removeLast.setVisible(FocusView.canRemove(current));
		delete.setVisible(!current.getRoute().isVerified());
		edit.setVisible(!current.getRoute().isVerified() && current.getPhase() != Run.Phase.RUNNING);
		modeRow.setVisible(current.getFixedMode() == null && RaidMode.isRaid(current.getRoute()));
		showActions();
		if (current.getMode() != mode.getSelectedItem())
		{
			showingMode = true;
			mode.setSelectedItem(current.getMode());
			showingMode = false;
		}
	}

	private void choosePage(SplitsView current)
	{
		Recording.View recording = current.getRecording();
		if (recording != null)
		{
			if (page != recordingPanel)
			{
				recordingPanel.clear();
				if (recording.getEdited() != null)
				{
					recordingPanel.edit(recording.getEdited(), current.getOptions());
				}
				open(recordingPanel);
			}
			recordingPanel.setPluginOptions(current.getPluginOptions(), recording.getEdited() == null ? null : current.getHistory().size());
			recordingPanel.show(recording);
		}
		else if (page == recordingPanel)
		{
			openHome();
		}
		else if ((page == home || page == setup) && current.getPhase() == Run.Phase.RUNNING && lastPhase != Run.Phase.RUNNING)
		{
			// A run that just started is what the player wants to see.
			open(timer);
		}
		else if (page == home && !controller.isSetUp())
		{
			openSetup();
		}
		lastPhase = current.getPhase();
	}

	private static String describeStart(Route route)
	{
		if (route.hasNamedStart())
		{
			return route.getStartName();
		}
		if (route.hasOtherStarts())
		{
			int others = route.getOtherStarts().size();
			return others > 1 ? route.getStartName() + " or " + others + " others"
				: route.getStartName() + " or " + GameEvent.describeStart(route.getOtherStarts().get(0));
		}
		return new Rooms(route).getStarts().size() > 1 ? "The path you enter first" : route.getStartName();
	}

	private static String describe(SplitsView view)
	{
		switch (view.getPhase())
		{
			case RUNNING:
				return view.getWarning() == null ? "Run in progress" : view.getWarning();
			case FINISHED:
				return "Finished. Same start to go again";
			default:
				return "Starts at: " + describeStart(view.getRoute()) + (view.getMode() == null ? "" : " (" + view.getMode() + ")");
		}
	}
}
