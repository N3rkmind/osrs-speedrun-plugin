package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

/**
 * The first page of the side panel: the look of the timer, and a grid of the speedruns to choose from.
 */
class HomePage extends JPanel
{
	private final SpeedrunPanel.Controller controller;
	private final Runnable onOpenTimer;
	private final LookChooser looks;
	private final JPanel grid = new JPanel(new GridLayout(0, 2, 7, 7));

	private List<Route> shownRoutes = List.of();
	private Route shownRoute;
	private Map<String, String> shownBests = Map.of();
	private TimeFormat shownFormat;
	/** The time of the run in progress, in ticks, or -1 if there is none. */
	private int shownTicks = -1;

	HomePage(SpeedrunPanel.Controller controller, Runnable onOpenSettings, Runnable onOpenTimer)
	{
		super(new BorderLayout(0, 10));
		this.controller = controller;
		this.onOpenTimer = onOpenTimer;
		setOpaque(false);

		JLabel title = new JLabel("Speedrun Splits");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Stone.ORANGE);

		JLabel question = new JLabel("Which speedrun today?");
		question.setFont(FontManager.getRunescapeFont());
		question.setForeground(Stone.DIMMED);

		looks = new LookChooser(controller::choose);

		JPanel choices = new JPanel(new BorderLayout(0, 10));
		choices.setOpaque(false);
		choices.add(looks, BorderLayout.NORTH);
		choices.add(question, BorderLayout.SOUTH);

		JPanel header = new JPanel(new BorderLayout(0, 8));
		header.setOpaque(false);
		header.add(title, BorderLayout.CENTER);
		header.add(Icons.button(Icons.SETTINGS, "Settings", onOpenSettings), BorderLayout.EAST);
		header.add(choices, BorderLayout.SOUTH);
		add(header, BorderLayout.NORTH);

		grid.setOpaque(false);
		add(grid, BorderLayout.CENTER);
	}

	void show(SplitsView view)
	{
		looks.show(view.getLook(), view.getCustomLook());
		int ticks = view.getPhase() == Run.Phase.RUNNING ? view.getTicks() : -1;
		if (view.getRoutes().equals(shownRoutes) && view.getRoute().equals(shownRoute)
			&& view.getPersonalBests().equals(shownBests) && view.getFormat() == shownFormat && ticks == shownTicks)
		{
			return;
		}
		boolean sameRoutes = view.getRoutes().equals(shownRoutes);
		shownRoutes = view.getRoutes();
		shownRoute = view.getRoute();
		shownBests = view.getPersonalBests();
		shownFormat = view.getFormat();
		shownTicks = ticks;
		if (!sameRoutes)
		{
			build();
		}

		for (int i = 0; i < shownRoutes.size(); i++)
		{
			Route route = shownRoutes.get(i);
			String best = shownBests.get(route.getId());
			boolean selected = route.equals(shownRoute);
			RouteTile tile = (RouteTile) grid.getComponent(i);
			if (selected && ticks >= 0)
			{
				tile.show("Running " + shownFormat.ticks(ticks), SplitsPainter.AHEAD, true);
			}
			else if (best == null)
			{
				tile.show("No time yet", SplitsPainter.DIMMED, selected);
			}
			else
			{
				tile.show("PB " + best, SplitsPainter.GOLD, selected);
			}
		}
	}

	private void build()
	{
		grid.removeAll();
		for (Route route : shownRoutes)
		{
			RouteTile tile = new RouteTile(route.getName(), () ->
			{
				if (!route.equals(shownRoute))
				{
					controller.select(route);
				}
				onOpenTimer.run();
			});
			controller.loadPicture(route, tile::setPicture);
			grid.add(tile);
		}
		grid.add(new RouteTile(null, () -> controller.setRecording(true)));
		revalidate();
		repaint();
	}
}
