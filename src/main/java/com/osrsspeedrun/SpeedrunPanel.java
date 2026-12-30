package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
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

		/** Whether the result of the last run is being shown over the game. */
		boolean isResultOverGame();

		void reset();

		void openSettings();

		/** Changes the look to this preset, or to the player's own one if it is null. */
		void choose(@Nullable Look.Preset preset);

		void select(Route route);

		void delete(Route route);

		/** Takes back the last finished run of the selected route. */
		void removeLastRun();

		/** Starts the making of a new route from nothing, or ends it. */
		void setRecording(boolean on);

		/** Opens the list the selected route was made with. */
		void edit();

		/** Stops adding what the player does to the recording, or goes on with it. */
		void setRecordingPaused(boolean paused);

		/** The events that happened before, outside of the Moons of Peril. */
		List<GameEvent> getSeenEvents();

		/** Adds an event to the recording as if it had just happened. */
		void addToRecording(GameEvent event);

		/** Takes the last event of the recording back. */
		void undoRecording();

		/** Saves the recording as a route made of the lines that are kept, the first of which starts the timer. */
		void save(String name, List<RecordedEvent> lines, RouteOptions options);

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

	private final Controller controller;
	private final HomePage home;
	private final JPanel timer = new JPanel(new BorderLayout(0, 8));
	private final JPanel settings = new JPanel(new BorderLayout(0, 8));
	private final RecordingPanel recordingPanel;

	private final FocusView focus = new FocusView();
	private final OverlayPreview preview = new OverlayPreview();
	private final LookChooser looks;
	private final JLabel status = new JLabel();
	private final PageHeader timerHeader = new PageHeader("", this::openHome);
	private final OptionsPanel options;
	private final JComboBox<RaidMode> mode = OptionsPanel.createChoice("Any mode", RaidMode.values());
	private final JPanel modeRow = OptionsPanel.createRow("Raid mode", mode);
	private boolean showingMode;
	private final JButton edit = Stone.button("Edit speedrun", this::edit);
	private final JButton toggleOptions = Stone.button(OptionsPanel.TITLE, this::toggleOptions);
	private final JButton reset = Stone.redButton("Stop run", this::stopOrReset);
	private final JButton delete = Stone.button("Delete this speedrun", this::confirmDelete);
	private final JButton removeLast = Stone.button("Remove last time", this::confirmRemoveLast);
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

		home = new HomePage(controller, () -> open(settings), () -> open(timer));
		recordingPanel = new RecordingPanel(controller, controller::loadIcon);
		options = new OptionsPanel(controller::setOptions);
		looks = new LookChooser(controller::choose);
		buildTimer();
		buildSettings();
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
		JPanel removal = new JPanel(new DynamicGridLayout(0, 1, 0, 8));
		removal.setOpaque(false);
		options.setVisible(false);
		modeRow.setVisible(false);
		mode.setToolTipText("Speedruns with the same start are told apart by it.");
		mode.addActionListener(e ->
		{
			if (!showingMode)
			{
				controller.setMode((RaidMode) mode.getSelectedItem());
			}
		});
		removal.add(toggleOptions);
		removal.add(options);
		removal.add(modeRow);
		removal.add(edit);
		removal.add(removeLast);
		removal.add(delete);
		footer.add(removal, BorderLayout.SOUTH);

		timer.setOpaque(false);
		timer.add(timerHeader, BorderLayout.NORTH);
		timer.add(focus, BorderLayout.CENTER);
		timer.add(footer, BorderLayout.SOUTH);
	}

	private void buildSettings()
	{
		JButton all = Stone.button("All settings", controller::openSettings);

		JPanel top = new JPanel(new BorderLayout(0, 8));
		top.setOpaque(false);
		top.add(new PageHeader("Settings", this::openHome), BorderLayout.NORTH);
		top.add(looks, BorderLayout.SOUTH);

		settings.setOpaque(false);
		settings.add(top, BorderLayout.NORTH);
		settings.add(preview, BorderLayout.CENTER);
		settings.add(all, BorderLayout.SOUTH);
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
		revalidate();
		repaint();
	}

	private void stopOrReset()
	{
		boolean running = controller.getView().getPhase() == Run.Phase.RUNNING;
		controller.reset();
		if (running)
		{
			openHome();
		}
	}

	private void edit()
	{
		controller.edit();
	}

	private void toggleOptions()
	{
		options.setVisible(!options.isVisible());
		toggleOptions.setText(options.isVisible() ? "Hide settings" : OptionsPanel.TITLE);
		revalidate();
	}

	private void confirmRemoveLast()
	{
		SplitsView view = controller.getView();
		List<List<Split>> history = view.getHistory();
		if (history.isEmpty())
		{
			return;
		}
		List<Split> last = history.get(history.size() - 1);
		String time = view.getFormat().ticks(last.get(last.size() - 1).getTicks());
		int answer = JOptionPane.showConfirmDialog(this, "Remove your last time, " + time + "?",
			"Remove last time", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		if (answer == JOptionPane.YES_OPTION)
		{
			controller.removeLastRun();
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
		looks.show(current.getLook(), current.getCustomLook());
		timerHeader.setTitle(current.getRoute().getName());
		focus.show(current);
		preview.show(current);
		options.show(current.getOptions());
		status.setText(describe(current));
		reset.setText(current.getPhase() == Run.Phase.RUNNING ? "Stop run" : "Reset run");
		reset.setVisible(current.getPhase() != Run.Phase.WAITING);
		removeLast.setVisible(!current.getHistory().isEmpty() && (current.getPhase() != Run.Phase.RUNNING || current.getRoute().isLap()));
		delete.setVisible(current.getRoute().isCustom());
		edit.setVisible(current.getRoute().isCustom() && current.getPhase() != Run.Phase.RUNNING);
		modeRow.setVisible(options.isVisible() && current.getFixedMode() == null && RaidMode.isRaid(current.getRoute()));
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
			recordingPanel.show(recording);
		}
		else if (page == recordingPanel)
		{
			openHome();
		}
		else if (page == home && current.getPhase() == Run.Phase.RUNNING && lastPhase != Run.Phase.RUNNING)
		{
			// A run that just started is what the player wants to see.
			open(timer);
		}
		else if (page == timer && current.getPhase() == Run.Phase.FINISHED && lastPhase == Run.Phase.RUNNING
			&& controller.isResultOverGame() && !current.getRoute().isLap())
		{
			// The result stays over the game, so the next speedrun can be chosen here. The next lap of a course comes soon.
			openHome();
		}
		lastPhase = current.getPhase();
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
				return "Starts at: " + (new Rooms(view.getRoute()).getStarts().size() > 1 ? "The path you enter first" : view.getRoute().getStartName()) + (view.getMode() == null ? "" : " (" + view.getMode() + ")");
		}
	}
}
