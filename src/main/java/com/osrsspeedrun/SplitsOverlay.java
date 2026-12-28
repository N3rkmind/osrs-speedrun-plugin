package com.osrsspeedrun;

import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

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
		if (!plugin.isOverlayVisible())
		{
			return null;
		}

		SplitsView view = plugin.getView();
		SplitsPainter.paint(graphics, view, WIDTH);
		int height = SplitsPainter.height(view);
		if (config.showGraph() && view.getGraph().isAvailable())
		{
			graphics.translate(0, height);
			GraphPainter.paint(graphics, view.getGraph(), WIDTH);
			height += GraphPainter.HEIGHT;
		}
		return new Dimension(WIDTH, height);
	}
}
