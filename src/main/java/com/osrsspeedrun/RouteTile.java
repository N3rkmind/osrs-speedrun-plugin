package com.osrsspeedrun;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.annotation.Nullable;
import javax.swing.JComponent;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * A large square on the home page: a speedrun over its picture, or the one that makes a new speedrun.
 */
class RouteTile extends JComponent
{
	private static final int SIZE = 102;
	private static final int PICTURE_SIZE = 76;
	private static final Color TILE = new Color(0x1B1B20);
	private static final Color HOVER = new Color(255, 255, 255, 18);

	@Nullable
	private final String name;
	private String detail = "";
	private Color detailColor = SplitsPainter.DIMMED;
	private BufferedImage picture;
	private boolean selected;
	private boolean hovered;

	/**
	 * @param name the name of the speedrun, or null for the tile that makes a new one
	 */
	RouteTile(@Nullable String name, Runnable onClick)
	{
		this.name = name;
		setToolTipText(name == null ? "Do a run once and choose its splits" : name);
		setPreferredSize(new Dimension(SIZE, SIZE));
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				onClick.run();
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				hovered = true;
				repaint();
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				hovered = false;
				repaint();
			}
		});
	}

	void show(String detail, Color detailColor, boolean selected)
	{
		this.detail = detail;
		this.detailColor = detailColor;
		this.selected = selected;
		repaint();
	}

	void setPicture(BufferedImage picture)
	{
		this.picture = picture;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D graphics = (Graphics2D) g.create();
		int width = getWidth();
		int height = getHeight();
		graphics.setColor(TILE);
		graphics.fillRect(0, 0, width, height);

		if (name == null)
		{
			paintNew(graphics, width, height);
		}
		else
		{
			paintPicture(graphics, width);
			graphics.setPaint(new GradientPaint(0, height / 2f - 10, new Color(0, 0, 0, 0), 0, height - 24, new Color(0, 0, 0, 215)));
			graphics.fillRect(0, 0, width, height);
			graphics.setFont(FontManager.getRunescapeBoldFont());
			paintName(graphics, width - 12, height - 21);
			graphics.setFont(FontManager.getRunescapeSmallFont());
			SplitsPainter.drawLeft(graphics, detail, 6, height - 7, detailColor);
		}

		if (hovered)
		{
			graphics.setColor(HOVER);
			graphics.fillRect(0, 0, width, height);
		}
		graphics.setColor(selected ? ColorScheme.BRAND_ORANGE : SplitsPainter.SEPARATOR);
		graphics.drawRect(0, 0, width - 1, height - 1);
		graphics.dispose();
	}

	private void paintPicture(Graphics2D graphics, int width)
	{
		if (picture == null)
		{
			return;
		}
		// Whole steps keep the pixels of the small game icons sharp.
		int scale = Math.max(1, PICTURE_SIZE / Math.max(picture.getWidth(), picture.getHeight()));
		int pictureWidth = picture.getWidth() * scale;
		int pictureHeight = picture.getHeight() * scale;
		Graphics2D copy = (Graphics2D) graphics.create();
		copy.setComposite(AlphaComposite.SrcOver.derive(0.8f));
		copy.drawImage(picture, (width - pictureWidth) / 2, Math.max(2, (PICTURE_SIZE - pictureHeight) / 2), pictureWidth, pictureHeight, null);
		copy.dispose();
	}

	/** Writes the name on one line, or on two if it is too long. */
	private void paintName(Graphics2D graphics, int width, int bottom)
	{
		int end = name.length();
		while (end > 0 && graphics.getFontMetrics().stringWidth(name.substring(0, end)) > width)
		{
			end = name.lastIndexOf(' ', end - 1);
		}
		if (end <= 0 || end == name.length())
		{
			SplitsPainter.drawLeft(graphics, SplitsPainter.fit(graphics, name, width), 6, bottom, Color.WHITE);
			return;
		}
		SplitsPainter.drawLeft(graphics, name.substring(0, end), 6, bottom - 14, Color.WHITE);
		SplitsPainter.drawLeft(graphics, SplitsPainter.fit(graphics, name.substring(end + 1), width), 6, bottom, Color.WHITE);
	}

	private static void paintNew(Graphics2D graphics, int width, int height)
	{
		int x = width / 2;
		int y = height / 2 - 12;
		graphics.setColor(SplitsPainter.DIMMED);
		graphics.setStroke(new BasicStroke(3));
		graphics.drawLine(x - 12, y, x + 12, y);
		graphics.drawLine(x, y - 12, x, y + 12);
		graphics.setStroke(new BasicStroke(1));
		graphics.setFont(FontManager.getRunescapeFont());
		String text = "New speedrun";
		SplitsPainter.drawLeft(graphics, text, (width - graphics.getFontMetrics().stringWidth(text)) / 2, height - 21, Color.WHITE);
	}
}
