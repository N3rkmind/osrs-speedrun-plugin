package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.JComponent;

/**
 * The gold seal of a speedrun that comes with the plugin.
 */
class VerifiedBadge extends JComponent
{
	static final String MEANING = "Shared: checked, and the same for everyone";
	static final int SIZE = 17;

	private static final int POINTS = 8;

	VerifiedBadge()
	{
		setToolTipText(MEANING);
		setPreferredSize(new Dimension(SIZE, SIZE));
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		paint((Graphics2D) g, 0, (getHeight() - SIZE) / 2);
	}

	static void paint(Graphics2D target, int x, int y)
	{
		Graphics2D graphics = (Graphics2D) target.create();
		graphics.translate(x, y);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(Stone.GROOVE);
		graphics.fill(seal(SIZE / 2.0));
		graphics.setColor(SplitsPainter.GOLD);
		graphics.fill(seal(SIZE / 2.0 - 1));
		graphics.setColor(Stone.GROOVE);
		graphics.setStroke(new BasicStroke(2));
		graphics.drawPolyline(new int[]{5, 7, 11}, new int[]{8, 11, 6}, 3);
		graphics.dispose();
	}

	/** A circle with a wavy edge. */
	private static Path2D seal(double radius)
	{
		Path2D path = new Path2D.Double();
		for (int degrees = 0; degrees < 360; degrees += 5)
		{
			double angle = Math.toRadians(degrees);
			double distance = radius * (0.92 + 0.08 * Math.cos(POINTS * angle));
			double pointX = SIZE / 2.0 + distance * Math.cos(angle);
			double pointY = SIZE / 2.0 + distance * Math.sin(angle);
			if (degrees == 0)
			{
				path.moveTo(pointX, pointY);
			}
			else
			{
				path.lineTo(pointX, pointY);
			}
		}
		path.closePath();
		return path;
	}
}
