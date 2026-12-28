package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The sidebar panel. It shows the same timer as the overlay, and is where routes are chosen and made.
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

		/** Changes the look to this preset, or to the player's own one if it is null. */
		void choose(@Nullable Look.Preset preset);

		void select(Route route);

		void delete(Route route);

		void setRecording(boolean on);

		/** Saves a new route made of these events, the first of which starts the timer. */
		void save(String name, List<GameEvent> events);
	}

	private static final int REFRESH_MILLIS = 50;

	private final Controller controller;
	private final JComboBox<Route> routes = new JComboBox<>();
	private final JButton delete = new JButton("Delete");
	private final JLabel status = new JLabel();
	private final JButton reset = new JButton("Reset run");
	private final TimerView timerView = new TimerView();
	private final JPanel timer = new JPanel(new BorderLayout(0, 8));
	private final RecordingPanel recordingPanel;
	private final LookChooser looks;
	private final Timer refresh = new Timer(REFRESH_MILLIS, e -> refresh());

	private List<Route> shownRoutes = List.of();
	private Route shownRoute;

	SpeedrunPanel(Controller controller)
	{
		this.controller = controller;
		recordingPanel = new RecordingPanel(controller);
		setLayout(new BorderLayout(0, 8));

		JLabel title = new JLabel("Speedrun Splits");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);

		looks = new LookChooser(controller::choose);
		JPanel header = new JPanel(new BorderLayout(0, 8));
		header.setOpaque(false);
		header.add(title, BorderLayout.NORTH);
		header.add(looks, BorderLayout.SOUTH);
		add(header, BorderLayout.NORTH);

		timer.setOpaque(false);
		timer.add(buildChooser(), BorderLayout.NORTH);
		timer.add(timerView, BorderLayout.CENTER);
		timer.add(buildFooter(), BorderLayout.SOUTH);
		add(timer, BorderLayout.CENTER);
		refresh();
	}

	private JPanel buildChooser()
	{
		routes.setFocusable(false);
		routes.setRenderer(new DefaultListCellRenderer()
		{
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused)
			{
				String name = value == null ? "" : ((Route) value).getName();
				return super.getListCellRendererComponent(list, name, index, selected, focused);
			}
		});
		routes.addActionListener(e ->
		{
			Route chosen = (Route) routes.getSelectedItem();
			if (chosen != null && !chosen.equals(shownRoute))
			{
				shownRoute = chosen;
				controller.select(chosen);
			}
		});

		JButton create = new JButton("New speedrun");
		create.setFocusable(false);
		create.addActionListener(e -> controller.setRecording(true));
		delete.setFocusable(false);
		delete.addActionListener(e -> confirmDelete());

		JPanel buttons = new JPanel(new BorderLayout(8, 0));
		buttons.setOpaque(false);
		buttons.add(create, BorderLayout.CENTER);
		buttons.add(delete, BorderLayout.EAST);

		JPanel chooser = new JPanel(new BorderLayout(0, 8));
		chooser.setOpaque(false);
		chooser.add(routes, BorderLayout.NORTH);
		chooser.add(buttons, BorderLayout.SOUTH);
		return chooser;
	}

	private JPanel buildFooter()
	{
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		reset.setFocusable(false);
		reset.addActionListener(e -> controller.reset());

		JButton settings = new JButton("Settings");
		settings.setFont(FontManager.getRunescapeBoldFont());
		settings.setPreferredSize(new Dimension(0, 40));
		settings.setFocusable(false);
		settings.addActionListener(e -> controller.openSettings());

		JPanel footer = new JPanel(new BorderLayout(0, 8));
		footer.setOpaque(false);
		footer.add(status, BorderLayout.NORTH);
		footer.add(reset, BorderLayout.CENTER);
		footer.add(settings, BorderLayout.SOUTH);
		return footer;
	}

	private void confirmDelete()
	{
		Route route = controller.getView().getRoute();
		int answer = JOptionPane.showConfirmDialog(this, "Delete \"" + route.getName() + "\" and its records?",
			"Delete speedrun", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		if (answer == JOptionPane.YES_OPTION)
		{
			controller.delete(route);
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
		showRecording(current.getRecording());
		showRoutes(current);
		looks.show(current.getLook(), current.getCustomLook());
		timerView.show(current);
		status.setText(describe(current));
		reset.setEnabled(current.getPhase() != Run.Phase.WAITING);
		delete.setEnabled(current.getRoute().isCustom());
	}

	private void showRecording(@Nullable List<GameEvent> recording)
	{
		boolean shown = recordingPanel.getParent() == this;
		if (recording != null)
		{
			if (!shown)
			{
				recordingPanel.clear();
				swap(timer, recordingPanel);
			}
			recordingPanel.show(recording);
		}
		else if (shown)
		{
			swap(recordingPanel, timer);
		}
	}

	private void swap(JPanel from, JPanel to)
	{
		remove(from);
		add(to, BorderLayout.CENTER);
		revalidate();
		repaint();
	}

	private void showRoutes(SplitsView current)
	{
		if (current.getRoutes().equals(shownRoutes) && current.getRoute().equals(shownRoute))
		{
			return;
		}
		if (routes.isPopupVisible())
		{
			return;
		}
		// Set first, so that filling the list is not taken for a choice.
		shownRoutes = current.getRoutes();
		shownRoute = current.getRoute();
		DefaultComboBoxModel<Route> model = new DefaultComboBoxModel<>(shownRoutes.toArray(new Route[0]));
		model.setSelectedItem(shownRoute);
		routes.setModel(model);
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

	private static class TimerView extends JComponent
	{
		private SplitsView shown = SplitsView.EMPTY;

		// The step whose last runs are shown, or null.
		private Step selected;

		private TimerView()
		{
			MouseAdapter mouse = new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					Step step = SplitsPainter.stepAt(shown, e.getY());
					if (step != null)
					{
						selected = step.equals(selected) ? null : step;
						revalidate();
						repaint();
					}
				}

				@Override
				public void mouseMoved(MouseEvent e)
				{
					boolean onSplit = SplitsPainter.stepAt(shown, e.getY()) != null;
					setCursor(Cursor.getPredefinedCursor(onSplit ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
				}
			};
			addMouseListener(mouse);
			addMouseMotionListener(mouse);
		}

		private void show(SplitsView view)
		{
			if (!shown.getRoute().equals(view.getRoute()))
			{
				selected = null;
				revalidate();
			}
			else if (shown.getRows().size() != view.getRows().size() || !shown.getLook().equals(view.getLook()))
			{
				revalidate();
			}
			shown = view;
			repaint();
		}

		private Set<Section> getSections()
		{
			// Here the splits are also buttons, so they are always shown.
			Set<Section> sections = EnumSet.of(Section.TITLE, Section.SPLITS);
			sections.addAll(shown.getLook().getSections());
			return sections;
		}

		@Override
		public Dimension getPreferredSize()
		{
			int history = selected == null ? HistoryPainter.HINT_HEIGHT : HistoryPainter.HEIGHT;
			return new Dimension(0, SplitsPainter.height(shown, getSections()) + history);
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D copy = (Graphics2D) graphics.create();
			SplitsPainter.paint(copy, shown, getWidth(), getSections());
			copy.translate(0, SplitsPainter.height(shown, getSections()));
			if (selected == null)
			{
				HistoryPainter.paintHint(copy, getWidth());
			}
			else
			{
				SplitHistory history = SplitHistory.of(selected, shown.getHistory(), shown.getPersonalBestSplits());
				HistoryPainter.paint(copy, selected, history, shown.getFormat(), getWidth());
			}
			copy.dispose();
		}
	}
}
