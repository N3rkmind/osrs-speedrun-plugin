package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws the gap to the comparison over the run: above the middle line is ahead, below it is behind.
 */
@UtilityClass
class GraphPainter
{
	static final int HEIGHT = 76;

	private static final int MARGIN = 7;
	private static final Color AHEAD_AREA = new Color(61, 220, 107, 32);
	private static final Color BEHIND_AREA = new Color(255, 90, 79, 32);
	private static final Color BASELINE = new Color(255, 255, 255, 120);

	static void paint(Graphics2D graphics, SplitsView view, int width)
	{
		DeltaGraph graph = view.getGraph();
		int middle = HEIGHT / 2;
		graphics.setColor(SplitsPainter.BACKGROUND);
		graphics.fillRect(0, 0, width, HEIGHT);
		graphics.setFont(FontManager.getRunescapeSmallFont());

		if (!graph.isAvailable())
		{
			graphics.setColor(SplitsPainter.SEPARATOR);
			graphics.drawLine(0, 0, width - 1, 0);
			SplitsPainter.drawCentered(graphics, "Finish a run to see the graph", width, HEIGHT);
			return;
		}

		graphics.setColor(AHEAD_AREA);
		graphics.fillRect(0, 0, width, middle);
		graphics.setColor(BEHIND_AREA);
		graphics.fillRect(0, middle, width, HEIGHT - middle);
		graphics.setColor(BASELINE);
		graphics.drawLine(0, middle, width - 1, middle);

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int previousX = 0;
		int previousY = middle;
		for (DeltaGraph.Point point : graph.getPoints())
		{
			int x = Math.round((float) point.getTicks() / graph.getMaxTicks() * (width - MARGIN));
			int y = middle + Math.round((float) point.getDelta() / graph.getMaxDelta() * (middle - MARGIN));
			Color color = point.getDelta() <= 0 ? SplitsPainter.AHEAD : SplitsPainter.BEHIND;

			graphics.setColor(color);
			graphics.setStroke(new BasicStroke(2));
			graphics.drawLine(previousX, previousY, x, y);
			graphics.setColor(point.isLive() ? Color.WHITE : point.isGold() ? SplitsPainter.GOLD : color);
			graphics.fillOval(x - 3, y - 3, 7, 7);
			previousX = x;
			previousY = y;
		}
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

		// The run compared with is the middle line itself.
		SplitsPainter.drawRight(graphics, view.getComparisonName(), width - 3, middle - 3, view.getComparisonColor());
		SplitsPainter.drawLeft(graphics, "Ahead", 4, 13, SplitsPainter.DIMMED);
		SplitsPainter.drawLeft(graphics, "Behind", 4, HEIGHT - 4, SplitsPainter.DIMMED);
	}
}
