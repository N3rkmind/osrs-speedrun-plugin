package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import javax.swing.JComponent;
import net.runelite.client.ui.FontManager;

/**
 * Shows who the player races against: a runner in one lane, and the best run, the last one or a group of them in the other.
 */
class RacePicture extends JComponent
{
	private static final int HEIGHT = 158;
	private static final int LANE = 58;
	/** More runners than this do not fit. */
	private static final int MAX_RUNNERS = 5;
	private static final int DASH = 14;

	private ComparisonSource source = ComparisonSource.PERSONAL_BEST;
	private int runs = MAX_RUNNERS;
	private long age;

	RacePicture()
	{
		setPreferredSize(new Dimension(0, HEIGHT));
	}

	/**
	 * @param age for how long they have been running, in nanoseconds
	 */
	void show(RouteOptions options, long age)
	{
		source = options.getComparison() == null ? ComparisonSource.PERSONAL_BEST : options.getComparison();
		runs = options.getRuns() == null ? MAX_RUNNERS : options.getRuns();
		this.age = age;
		repaint();
	}

	String getCaption()
	{
		switch (source)
		{
			case AVERAGE:
				return "You vs your last " + runs + " runs";
			case LAST_RUN:
				return "You vs the run before";
			default:
				return "You vs your record";
		}
	}

	private Color getColor()
	{
		switch (source)
		{
			case AVERAGE:
				return SplitsPainter.AVERAGE;
			case LAST_RUN:
				return Color.WHITE;
			default:
				return SplitsPainter.GOLD;
		}
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D graphics = (Graphics2D) g.create();
		Stone.paintFlat(graphics, getWidth(), getHeight(), false);
		graphics.setFont(FontManager.getRunescapeBoldFont());
		SplitsPainter.drawCentered(graphics, getCaption(), getWidth(), 34);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		double seconds = age / 1e9;
		// They take turns in front.
		double lead = 14 * Math.sin(seconds * 1.3);
		double middle = getWidth() / 2.0 + 12;
		int first = 34 + LANE - 8;
		int second = first + LANE;
		paintGround(graphics, first, seconds);
		paintGround(graphics, second, seconds);
		if (source == ComparisonSource.AVERAGE)
		{
			int count = Math.min(MAX_RUNNERS, runs);
			for (int i = 0; i < count; i++)
			{
				paintRunner(graphics, middle - lead + (i - (count - 1) / 2.0) * 24, first, seconds + i * 0.13, getColor());
			}
		}
		else
		{
			paintRunner(graphics, middle - lead, first, seconds, getColor());
			if (source == ComparisonSource.PERSONAL_BEST)
			{
				paintCrown(graphics, middle - lead + 2, first - 38);
			}
		}
		paintRunner(graphics, middle + lead, second, seconds + 0.2, Stone.ORANGE);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		SplitsPainter.drawLeft(graphics, "You", 10, second - 12, Stone.ORANGE);
		graphics.dispose();
	}

	/** The marks on the ground go by, as they run on the spot. */
	private void paintGround(Graphics2D graphics, int y, double seconds)
	{
		graphics.setColor(Stone.GROOVE);
		graphics.fillRect(8, y, getWidth() - 16, 2);
		Graphics2D marks = (Graphics2D) graphics.create(8, y, getWidth() - 16, 6);
		marks.setColor(Stone.DIMMED);
		int offset = (int) (seconds * 60 % (2 * DASH));
		for (int x = -offset; x < getWidth(); x += 2 * DASH)
		{
			marks.fillRect(x, 4, DASH, 1);
		}
		marks.dispose();
	}

	/**
	 * @param x the middle of the runner
	 * @param y the ground
	 */
	private static void paintRunner(Graphics2D graphics, double x, double y, double seconds, Color color)
	{
		double swing = Math.sin(seconds * 11);
		double up = y - Math.abs(Math.cos(seconds * 11)) * 2;
		graphics.setColor(color);
		graphics.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.fill(new Ellipse2D.Double(x - 2, up - 34, 9, 9));
		graphics.draw(new Line2D.Double(x + 1, up - 22, x - 1, up - 13));
		for (int side = -1; side <= 1; side += 2)
		{
			double step = side * swing;
			// The knee is in front of the foot that is behind.
			paintLimb(graphics, x - 1, up - 13, x + 2 + 5 * step, up - 7, x - 1 + 9 * step, up - 2 - Math.max(0, -step) * 4);
			paintLimb(graphics, x + 1, up - 21, x - 1 - 5 * step, up - 16, x + 3 - 7 * step, up - 14 - Math.max(0, -step) * 3);
		}
	}

	private static void paintLimb(Graphics2D graphics, double x1, double y1, double x2, double y2, double x3, double y3)
	{
		Path2D limb = new Path2D.Double();
		limb.moveTo(x1, y1);
		limb.lineTo(x2, y2);
		limb.lineTo(x3, y3);
		graphics.draw(limb);
	}

	private static void paintCrown(Graphics2D graphics, double x, double y)
	{
		Path2D crown = new Path2D.Double();
		crown.moveTo(x - 6, y);
		crown.lineTo(x - 7, y - 8);
		crown.lineTo(x - 3, y - 4);
		crown.lineTo(x, y - 9);
		crown.lineTo(x + 3, y - 4);
		crown.lineTo(x + 7, y - 8);
		crown.lineTo(x + 6, y);
		crown.closePath();
		graphics.setColor(SplitsPainter.GOLD);
		graphics.fill(crown);
	}
}
