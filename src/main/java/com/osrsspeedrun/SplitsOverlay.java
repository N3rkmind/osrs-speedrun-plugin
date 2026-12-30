package com.osrsspeedrun;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.EnumSet;
import java.util.Set;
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
		int height = 0;
		if (plugin.isOverlayVisible())
		{
			SplitsView view = plugin.getView();
			Set<Section> sections = getSections(view);
			SplitsPainter.paint(graphics, view, WIDTH, sections);
			height = SplitsPainter.height(view, sections);
			if (view.getWarning() != null)
			{
				SplitsPainter.paintWarning(graphics, view.getWarning(), height, WIDTH);
				height += SplitsPainter.WARNING_HEIGHT;
			}

			Finish finish = plugin.getFinish();
			if (finish != null)
			{
				FinishPainter.paintBanner(graphics, finish, height, WIDTH, config.finishAnimation());
				height += FinishPainter.BANNER_HEIGHT;
				if (config.finishCountdown())
				{
					float left = 1 - finish.getAgeMillis() / (config.finishSeconds() * 1000f);
					FinishPainter.paintCountdown(graphics, finish, left, height, WIDTH);
					height += FinishPainter.COUNTDOWN_HEIGHT;
				}
				if (config.finishAnimation() && finish.isCounted())
				{
					FinishPainter.paintEffects(graphics, finish, WIDTH, height);
				}
			}
		}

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

	private static Set<Section> getSections(SplitsView view)
	{
		Set<Section> sections = EnumSet.noneOf(Section.class);
		sections.addAll(view.getLook().getSections());
		if (view.isStartShared())
		{
			sections.add(Section.TITLE);
		}
		if (!view.getGraph().isAvailable())
		{
			sections.remove(Section.GRAPH);
		}
		return sections;
	}
}
