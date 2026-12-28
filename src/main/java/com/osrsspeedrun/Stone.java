package com.osrsspeedrun;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JButton;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * The look of the side panel: carved stone and gold, like the menus of the game.
 */
@UtilityClass
class Stone
{
	static final Color BACKGROUND = new Color(0x2E261B);
	static final Color CARD = new Color(0x3E3529);
	static final Color CARD_LIGHT = new Color(0x4A3F2F);
	static final Color CARD_DARK = new Color(0x352C20);
	static final Color CURRENT = new Color(0x5A4A30);
	static final Color GROOVE = new Color(0x15110B);
	static final Color ORANGE = new Color(0xFF981F);
	static final Color YELLOW = new Color(0xFFFF00);
	static final Color DIMMED = new Color(0xCDBD9F);

	private static final Color EDGE_LIGHT = new Color(0x5C4F3C);
	private static final Color EDGE_DARK = new Color(0x1F1910);
	private static final Color RED_TOP = new Color(0x6B1F17);
	private static final Color RED_BOTTOM = new Color(0x4A130D);
	private static final Color RED_LIGHT = new Color(0x9C3A2F);
	private static final Color RED_DARK = new Color(0x2A0A06);

	static void paintCard(Graphics2D graphics, int x, int y, int width, int height)
	{
		paintBlock(graphics, x, y, width, height, CARD, CARD, EDGE_LIGHT, EDGE_DARK);
	}

	/**
	 * Draws a raised block with lit upper left edges.
	 */
	static void paintBlock(Graphics2D graphics, int x, int y, int width, int height, Color top, Color bottom, Color light, Color dark)
	{
		graphics.setPaint(new GradientPaint(0, y, top, 0, y + height, bottom));
		graphics.fillRect(x, y, width, height);
		for (int edge = 0; edge < 2; edge++)
		{
			int right = x + width - 1 - edge;
			int lower = y + height - 1 - edge;
			graphics.setColor(light);
			graphics.drawLine(x + edge, y + edge, right, y + edge);
			graphics.drawLine(x + edge, y + edge, x + edge, lower);
			graphics.setColor(dark);
			graphics.drawLine(x + edge, lower, right, lower);
			graphics.drawLine(right, y + edge, right, lower);
		}
	}

	static void paintHero(Graphics2D graphics, int x, int y, int width, int height)
	{
		paintBlock(graphics, x, y, width, height, CARD_LIGHT, CARD_DARK, EDGE_LIGHT, EDGE_DARK);
	}

	static JButton button(String text, Runnable onClick)
	{
		return new Button(text, false, onClick);
	}

	/**
	 * Makes a red button, for what ends or removes something.
	 */
	static JButton redButton(String text, Runnable onClick)
	{
		return new Button(text, true, onClick);
	}

	private static class Button extends JButton
	{
		private final boolean red;

		private Button(String text, boolean red, Runnable onClick)
		{
			super(text);
			this.red = red;
			setFont(FontManager.getRunescapeBoldFont());
			setPreferredSize(new Dimension(0, 32));
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusable(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addActionListener(e -> onClick.run());
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D graphics = (Graphics2D) g.create();
			boolean pressed = getModel().isArmed();
			boolean active = red && isEnabled();
			Color top = active ? RED_TOP : CARD_LIGHT;
			Color bottom = active ? RED_BOTTOM : CARD_DARK;
			Color light = active ? RED_LIGHT : EDGE_LIGHT;
			Color dark = active ? RED_DARK : EDGE_DARK;
			paintBlock(graphics, 0, 0, getWidth(), getHeight(), pressed ? bottom : top, pressed ? top : bottom, pressed ? dark : light, pressed ? light : dark);
			if (getModel().isRollover() && isEnabled())
			{
				graphics.setColor(new Color(255, 255, 255, 18));
				graphics.fillRect(0, 0, getWidth(), getHeight());
			}

			if (getIcon() != null)
			{
				getIcon().paintIcon(this, graphics, (getWidth() - getIcon().getIconWidth()) / 2, (getHeight() - getIcon().getIconHeight()) / 2);
			}
			else
			{
				graphics.setFont(getFont());
				int left = (getWidth() - graphics.getFontMetrics().stringWidth(getText())) / 2;
				int baseline = (getHeight() + graphics.getFontMetrics().getAscent()) / 2 - 1;
				SplitsPainter.drawLeft(graphics, getText(), left, baseline, !isEnabled() ? EDGE_LIGHT : red ? SplitsPainter.GOLD : ORANGE);
			}
			graphics.dispose();
		}
	}
}
