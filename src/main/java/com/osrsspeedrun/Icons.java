package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import lombok.experimental.UtilityClass;

/**
 * The icons of the side panel, drawn here so that no image files are needed.
 */
@UtilityClass
class Icons
{
	private static final int SIZE = 18;

	static final ImageIcon SETTINGS = new ImageIcon(gear());
	static final ImageIcon BACK = new ImageIcon(arrow());

	static final ImageIcon START = new ImageIcon(start());
	static final ImageIcon FINISH = new ImageIcon(flag());

	private static BufferedImage start()
	{
		BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = start(image);
		graphics.setColor(SplitsPainter.AHEAD);
		graphics.fillPolygon(new int[]{5, 14, 5}, new int[]{3, 9, 15}, 3);
		graphics.dispose();
		return image;
	}

	/** A chequered flag. */
	private static BufferedImage flag()
	{
		BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = start(image);
		graphics.fillRect(2, 1, 2, 16);
		for (int column = 0; column < 4; column++)
		{
			for (int row = 0; row < 3; row++)
			{
				graphics.setColor((column + row) % 2 == 0 ? Color.WHITE : Color.BLACK);
				graphics.fillRect(4 + column * 3, 2 + row * 3, 3, 3);
			}
		}
		graphics.dispose();
		return image;
	}

	static JButton button(ImageIcon icon, String tooltip, Runnable onClick)
	{
		JButton button = Stone.button("", onClick);
		button.setIcon(icon);
		button.setToolTipText(tooltip);
		button.setPreferredSize(new Dimension(30, 28));
		return button;
	}

	private static BufferedImage gear()
	{
		BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = start(image);
		double center = SIZE / 2.0;
		Area gear = new Area(new Ellipse2D.Double(3, 3, SIZE - 6, SIZE - 6));
		for (int tooth = 0; tooth < 4; tooth++)
		{
			Area bar = new Area(new Rectangle2D.Double(center - 2, 0.5, 4, SIZE - 1));
			bar.transform(AffineTransform.getRotateInstance(Math.PI * tooth / 4, center, center));
			gear.add(bar);
		}
		gear.subtract(new Area(new Ellipse2D.Double(center - 2.7, center - 2.7, 5.4, 5.4)));
		graphics.fill(gear);
		graphics.dispose();
		return image;
	}

	private static BufferedImage arrow()
	{
		BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = start(image);
		graphics.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawPolyline(new int[]{8, 3, 8}, new int[]{4, 9, 14}, 3);
		graphics.drawLine(3, 9, 15, 9);
		graphics.dispose();
		return image;
	}

	private static Graphics2D start(BufferedImage image)
	{
		Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(new Color(0xFF981F));
		return graphics;
	}
}
