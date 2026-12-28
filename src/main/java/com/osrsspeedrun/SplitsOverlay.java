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

			Finish finish = plugin.getFinish();
			if (finish != null)
			{
				FinishPainter.paintBanner(graphics, finish, height, WIDTH, config.finishAnimation());
				height += FinishPainter.BANNER_HEIGHT;
				if (config.finishAnimation())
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

	private Set<Section> getSections(SplitsView view)
	{
		Set<Section> sections = EnumSet.noneOf(Section.class);
		addIf(sections, Section.TITLE, config.showTitle());
		addIf(sections, Section.SPLITS, config.showSplits());
		addIf(sections, Section.TIMER, config.showTimer());
		addIf(sections, Section.PERSONAL_BEST, config.showPersonalBest());
		addIf(sections, Section.CURRENT_SPLIT, config.showCurrentSplit());
		addIf(sections, Section.GRAPH, config.showGraph() && view.getGraph().isAvailable());
		addIf(sections, Section.PREVIOUS_SEGMENT, config.showPreviousSegment());
		addIf(sections, Section.BEST_POSSIBLE_TIME, config.showBestPossibleTime());
		addIf(sections, Section.SUM_OF_BEST, config.showSumOfBest());
		return sections;
	}

	private static void addIf(Set<Section> sections, Section section, boolean shown)
	{
		if (shown)
		{
			sections.add(section);
		}
	}
}
