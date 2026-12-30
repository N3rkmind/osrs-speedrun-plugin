package com.osrsspeedrun;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

/**
 * A list of the parts of the timer, each with a box to tick if it is to be shown. The first box hides them all.
 */
class LookParts extends JPanel
{
	private Look look = Look.CLASSIC;

	/**
	 * @param onChange gets the look after a part was turned on or off
	 */
	LookParts(Consumer<Look> onChange)
	{
		super(new GridLayout(0, 2, 2, 0));
		setOpaque(false);
		add(new Box("Hidden", "Shows nothing over the game", onChange, Look::isHidden, look -> look.withHidden(!look.isHidden())));
		// Alone on its line, so that the parts stay in pairs.
		add(new JLabel());
		for (Look.Part part : Look.Part.values())
		{
			add(new Box(part.displayName, part.description, onChange, look -> !look.isHidden() && look.has(part), look -> look.toggle(part)));
		}
	}

	void show(Look look)
	{
		if (!look.equals(this.look))
		{
			this.look = look;
			repaint();
		}
	}

	private class Box extends JComponent
	{
		private static final int HEIGHT = 20;
		private static final int SIZE = 11;

		private final Predicate<Look> ticked;
		private boolean hovered;

		private Box(String name, String description, Consumer<Look> onChange, Predicate<Look> ticked, UnaryOperator<Look> toggle)
		{
			this.ticked = ticked;
			setName(name);
			setToolTipText(description);
			setPreferredSize(new Dimension(0, HEIGHT));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					Look changed = toggle.apply(look);
					if (!changed.equals(look))
					{
						// At once, so that a quick click on another one adds to this.
						LookParts.this.show(changed);
						onChange.accept(changed);
					}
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

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D graphics = (Graphics2D) g.create();
			boolean shown = ticked.test(look);
			int top = (getHeight() - SIZE) / 2;
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setColor(shown ? Stone.ORANGE : Stone.GROOVE);
			graphics.fillRoundRect(0, top, SIZE, SIZE, 4, 4);
			if (shown)
			{
				graphics.setColor(Stone.GROOVE);
				graphics.drawPolyline(new int[]{2, 4, 8}, new int[]{top + 5, top + 8, top + 2}, 3);
				graphics.drawPolyline(new int[]{2, 4, 8}, new int[]{top + 6, top + 9, top + 3}, 3);
			}
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
			graphics.setFont(FontManager.getRunescapeSmallFont());
			SplitsPainter.drawLeft(graphics, getName(), SIZE + 5, top + 10, hovered ? Stone.ORANGE : shown ? Color.WHITE : Stone.DIMMED);
			graphics.dispose();
		}
	}
}
