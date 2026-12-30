package com.osrsspeedrun;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Insets;
import javax.swing.JTextField;
import net.runelite.client.ui.FontManager;

/**
 * Where the player names something that already has a name. That one is shown until they type another.
 */
class NameField extends JTextField
{
	private String usual = "";

	NameField()
	{
		setFont(FontManager.getRunescapeFont());
		setBackground(Stone.GROOVE);
		setForeground(Stone.YELLOW);
		setCaretColor(Color.WHITE);
	}

	void setUsual(String usual)
	{
		if (!usual.equals(this.usual))
		{
			this.usual = usual;
			repaint();
		}
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		super.paintComponent(g);
		if (getText().isEmpty())
		{
			Insets insets = getInsets();
			g.setFont(getFont());
			g.setColor(Stone.DIMMED);
			g.drawString(usual, insets.left, (getHeight() + g.getFontMetrics().getAscent()) / 2 - 1);
		}
	}
}
