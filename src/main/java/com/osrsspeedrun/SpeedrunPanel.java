package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.runelite.client.ui.ColorScheme;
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

		void setRecording(boolean on);

		/** The events that happened before, outside of the Moons of Peril. */
		List<GameEvent> getSeenEvents();

		/** Adds an event to the recording as if it had just happened. */
		void addToRecording(GameEvent event);

		/** Saves a new route made of these events, the first of which starts the timer. */
		void save(String name, List<GameEvent> events);

		/** Finds a picture for a route. It is passed on later, or never if there is none. */
		void loadPicture(Route route, Consumer<BufferedImage> onLoaded);
	}

	private static final int REFRESH_MILLIS = 50;

	private final Controller controller;
	private final HomePage home;
	private final JPanel timer = new JPanel(new BorderLayout(0, 8));
	private final JPanel settings = new JPanel(new BorderLayout(0, 8));
	private final RecordingPanel recordingPanel;

	private final TimerView timerView = new TimerView();
	private final TimerView preview = new TimerView();
	private final LookChooser looks;
	private final JLabel status = new JLabel();
	private final JButton reset = new JButton("Reset run");
	private final JButton delete = new JButton("Delete this speedrun");
	private final Timer refresh = new Timer(REFRESH_MILLIS, e -> refresh());

	private JPanel page;
	private Run.Phase lastPhase = Run.Phase.WAITING;

	SpeedrunPanel(Controller controller)
	{
		this.controller = controller;
		setLayout(new BorderLayout());

		home = new HomePage(controller, () -> open(settings), () -> open(timer));
		recordingPanel = new RecordingPanel(controller);
		looks = new LookChooser(controller::choose);
		buildTimer();
		buildSettings();
		open(home);
		refresh();
	}

	private void buildTimer()
	{
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		reset.setFocusable(false);
		reset.addActionListener(e -> stopOrReset());
		delete.setFocusable(false);
		delete.addActionListener(e -> confirmDelete());

		JPanel footer = new JPanel(new BorderLayout(0, 8));
		footer.setOpaque(false);
		footer.add(status, BorderLayout.NORTH);
		footer.add(reset, BorderLayout.CENTER);
		footer.add(delete, BorderLayout.SOUTH);

		timer.setOpaque(false);
		timer.add(new PageHeader("All speedruns", this::openHome), BorderLayout.NORTH);
		timer.add(timerView, BorderLayout.CENTER);
		timer.add(footer, BorderLayout.SOUTH);
	}

	private void buildSettings()
	{
		JButton all = new JButton("All settings");
		all.setFont(FontManager.getRunescapeBoldFont());
		all.setPreferredSize(new Dimension(0, 40));
		all.setFocusable(false);
		all.addActionListener(e -> controller.openSettings());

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
		timerView.show(current);
		preview.show(current);
		status.setText(describe(current));
		reset.setText(current.getPhase() == Run.Phase.RUNNING ? "Stop run" : "Reset run");
		reset.setEnabled(current.getPhase() != Run.Phase.WAITING);
		delete.setVisible(current.getRoute().isCustom());
	}

	private void choosePage(SplitsView current)
	{
		List<GameEvent> recording = current.getRecording();
		if (recording != null)
		{
			if (page != recordingPanel)
			{
				recordingPanel.clear();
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
		else if (page == timer && current.getPhase() == Run.Phase.FINISHED && lastPhase == Run.Phase.RUNNING && controller.isResultOverGame())
		{
			// The result stays over the game, so the next speedrun can be chosen here.
			openHome();
		}
		lastPhase = current.getPhase();
	}

	private static String describe(SplitsView view)
	{
		switch (view.getPhase())
		{
			case RUNNING:
				return "Run in progress";
			case FINISHED:
				return "Finished. Same start to go again";
			default:
				return "Starts at: " + view.getRoute().getStartName();
		}
	}
}
