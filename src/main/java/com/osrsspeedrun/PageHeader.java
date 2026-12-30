package com.osrsspeedrun;

import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

/**
 * The top of a page, with an arrow back to the home page.
 */
class PageHeader extends JPanel
{
	private final JLabel title = new JLabel();
	private final JLabel version = new JLabel();
	private final JPanel mark = new JPanel(new BorderLayout(5, 0));

	PageHeader(String text, Runnable onBack)
	{
		super(new BorderLayout(8, 0));
		setOpaque(false);
		JButton back = Icons.button(Icons.BACK, "Back to all speedruns", onBack);
		title.setText(text);
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Stone.ORANGE);
		add(back, BorderLayout.WEST);
		version.setFont(FontManager.getRunescapeSmallFont());
		version.setForeground(RouteTile.VERSION_TEXT);
		mark.setOpaque(false);
		mark.add(version, BorderLayout.CENTER);
		mark.add(new VerifiedBadge(), BorderLayout.EAST);
		mark.setVisible(false);
		add(title, BorderLayout.CENTER);
		add(mark, BorderLayout.EAST);
	}

	void setVerified(boolean verified, int version)
	{
		this.version.setText("v" + version);
		mark.setVisible(verified);
	}

	void setTitle(String text)
	{
		title.setText(text);
	}
}
