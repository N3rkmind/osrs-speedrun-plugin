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

	@Inject
	SplitsOverlay(SpeedrunPlugin plugin)
	{
		super(plugin);
		this.plugin = plugin;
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
		return new Dimension(WIDTH, SplitsPainter.height(view));
	}
}
