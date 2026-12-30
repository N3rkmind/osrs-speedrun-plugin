package com.osrsspeedrun;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;
import net.runelite.client.ui.FontManager;

/**
 * A large square on the home page: a speedrun over its picture.
 */
class RouteTile extends JComponent
{
	private static final int SIZE = 102;
	private static final int PICTURE_SIZE = 76;
	private static final Color HOVER = new Color(255, 255, 255, 18);
	/** Hard to see on purpose: only for who looks for it. */
	private static final Color VERSION_BAND = new Color(255, 255, 255, 10);
	static final Color VERSION_TEXT = new Color(255, 255, 255, 70);

	private final String name;
	private String detail = "";
	private Color detailColor = SplitsPainter.DIMMED;
	private BufferedImage picture;
	/** Null unless it comes with the plugin. */
	private String version;
	private boolean selected;
	private boolean hovered;

	RouteTile(String name, Runnable onClick)
	{
		this.name = name;
		setToolTipText(name);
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

	/** Marks a speedrun that comes with the plugin. */
	void setVerified(int version)
	{
		this.version = "v" + version;
		setToolTipText(name + ", version " + version + ". " + VerifiedBadge.MEANING);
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
		Stone.paintHero(graphics, 0, 0, width, height);

		paintPicture(graphics, width);
		graphics.setPaint(new GradientPaint(0, height / 2f - 10, new Color(21, 17, 11, 0), 0, height - 24, new Color(21, 17, 11, 225)));
		graphics.fillRect(2, 2, width - 4, height - 4);
		graphics.setFont(FontManager.getRunescapeBoldFont());
		paintName(graphics, width - 12, height - 21);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		SplitsPainter.drawLeft(graphics, detail, 6, height - 7, detailColor);
		if (version != null)
		{
			VerifiedBadge.paint(graphics, width - VerifiedBadge.SIZE - 5, 5);
			paintVersion(graphics, width, height);
		}

		if (hovered)
		{
			graphics.setColor(HOVER);
			graphics.fillRect(0, 0, width, height);
		}
		if (selected)
		{
			graphics.setColor(Stone.ORANGE);
			graphics.drawRect(0, 0, width - 1, height - 1);
			graphics.drawRect(1, 1, width - 3, height - 3);
		}
		graphics.dispose();
	}

	private void paintVersion(Graphics2D graphics, int width, int height)
	{
		int bandWidth = graphics.getFontMetrics().stringWidth(version) + 6;
		int left = width - 2 - bandWidth;
		graphics.setColor(VERSION_BAND);
		graphics.fillRect(left, height - 15, bandWidth, 13);
		graphics.setColor(VERSION_TEXT);
		graphics.drawString(version, left + 3, height - 4);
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
}
