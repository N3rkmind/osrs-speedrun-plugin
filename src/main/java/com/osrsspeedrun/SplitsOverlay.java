package com.osrsspeedrun;

import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * The timer over the game, with the event messages under it.
 */
class SplitsOverlay extends Overlay
{
	private static final int WIDTH = 214;

	private final SpeedrunPlugin plugin;
	private final SpeedrunConfig config;

	@Inject
	SplitsOverlay(SpeedrunPlugin plugin, SpeedrunConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		int height = plugin.isOverlayVisible() ? paintTimer(graphics) : 0;
		EventDrops drops = plugin.getEventDrops();
		if (!drops.isEmpty())
		{
			// Without the timer, the messages take its place, so they are always found in the same corner.
			graphics.translate(0, height);
			EventDropsPainter.paint(graphics, drops, plugin::getColor, WIDTH);
			height += EventDropsPainter.HEIGHT;
		}
		return height == 0 ? null : new Dimension(WIDTH, height);
	}

	private int paintTimer(Graphics2D graphics)
	{
		SplitsView view = plugin.getView();
		SplitsPainter.paint(graphics, view, WIDTH);
		int height = SplitsPainter.height(view);
		if (config.showGraph() && view.getGraph().isAvailable())
		{
			Graphics2D copy = (Graphics2D) graphics.create();
			copy.translate(0, height);
			GraphPainter.paint(copy, view.getGraph(), WIDTH);
			copy.dispose();
			height += GraphPainter.HEIGHT;
		}
		return height;
	}
}
