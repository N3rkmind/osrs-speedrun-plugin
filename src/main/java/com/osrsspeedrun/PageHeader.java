package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

/**
 * The top of a page, with an arrow back to the home page.
 */
class PageHeader extends JPanel
{
	PageHeader(String text, Runnable onBack)
	{
		super(new BorderLayout(8, 0));
		setOpaque(false);
		JButton back = Icons.button(Icons.BACK, "Back to all speedruns", onBack);
		JLabel title = new JLabel(text);
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		add(back, BorderLayout.WEST);
		add(title, BorderLayout.CENTER);
	}
}
