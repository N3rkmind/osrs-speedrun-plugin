package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * A row of small pictures of the ready-made looks, and of the player's own one.
 */
class LookChooser extends JPanel
{
	private final List<Tile> tiles = new ArrayList<>();

	/**
	 * @param onChoose gets the chosen preset, or null for the player's own look
	 */
	LookChooser(Consumer<Look.Preset> onChoose)
	{
		super(new BorderLayout(0, 4));
		setOpaque(false);
		JLabel title = new JLabel("Look");
		title.setFont(FontManager.getRunescapeSmallFont());
		title.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		add(title, BorderLayout.NORTH);

		JPanel row = new JPanel(new GridLayout(1, 0, 4, 0));
		row.setOpaque(false);
		for (Look.Preset preset : Look.Preset.values())
		{
			tiles.add(new Tile(preset, preset.displayName, preset.description, onChoose));
		}
		tiles.add(new Tile(null, "Custom", "Your own choice from the settings", onChoose));
		tiles.forEach(row::add);
		add(row, BorderLayout.CENTER);
	}

	/**
	 * @param custom the player's own look, or null if there is none yet
	 */
	void show(Look current, @Nullable Look custom)
	{
		Look.Preset preset = current.getPreset();
		for (Tile tile : tiles)
		{
			tile.show(tile.preset == preset, tile.preset != null ? tile.preset.look : preset == null ? current : custom);
		}
	}

	private static class Tile extends JComponent
	{
		private static final int PICTURE_HEIGHT = 50;
		private static final Color LINE = new Color(0x77777F);

		private final Look.Preset preset;
		private final String name;
		private Look look;
		private boolean selected;

		private Tile(@Nullable Look.Preset preset, String name, String description, Consumer<Look.Preset> onChoose)
		{
			this.preset = preset;
			this.name = name;
			setToolTipText(description);
			setPreferredSize(new Dimension(0, PICTURE_HEIGHT + 16));
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					if (look != null && !selected)
					{
						onChoose.accept(preset);
					}
				}
			});
		}

		private void show(boolean selected, @Nullable Look look)
		{
			if (this.selected != selected || !Objects.equals(this.look, look))
			{
				this.selected = selected;
				this.look = look;
				setCursor(Cursor.getPredefinedCursor(look == null || selected ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
				repaint();
			}
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D graphics = (Graphics2D) g.create();
			int width = getWidth();
			graphics.setColor(SplitsPainter.BACKGROUND);
			graphics.fillRect(0, 0, width, PICTURE_HEIGHT);
			if (look != null)
			{
				Graphics2D picture = (Graphics2D) graphics.create(1, 1, width - 2, PICTURE_HEIGHT - 2);
				paintPicture(picture, width - 2);
				picture.dispose();
			}
			graphics.setColor(selected ? ColorScheme.BRAND_ORANGE : SplitsPainter.SEPARATOR);
			graphics.drawRect(0, 0, width - 1, PICTURE_HEIGHT - 1);

			graphics.setFont(FontManager.getRunescapeSmallFont());
			int left = (width - graphics.getFontMetrics().stringWidth(name)) / 2;
			SplitsPainter.drawLeft(graphics, name, left, PICTURE_HEIGHT + 13,
				selected ? ColorScheme.BRAND_ORANGE : look == null ? LINE : Color.WHITE);
			graphics.dispose();
		}

		private void paintPicture(Graphics2D graphics, int width)
		{
			int left = 4;
			int right = width - 5;
			int y = 5;
			for (Section section : Section.values())
			{
				if (!look.getSections().contains(section))
				{
					continue;
				}
				switch (section)
				{
					case TITLE:
						line(graphics, width / 2 - 7, width / 2 + 7, y, Color.WHITE);
						y += 4;
						break;
					case SPLITS:
						for (int row = 0; row < 3; row++)
						{
							line(graphics, left, left + 12, y, LINE);
							line(graphics, right - 6, right, y, LINE);
							y += 3;
						}
						y++;
						break;
					case TIMER:
						graphics.setColor(SplitsPainter.AHEAD);
						graphics.fillRect(right - 16, y, 17, 5);
						y += 8;
						break;
					case PERSONAL_BEST:
						// Beside the time, too small to see here.
						break;
					case GRAPH:
						y = paintGraphs(graphics, left, right, y);
						break;
					default:
						line(graphics, left, left + 14, y, LINE);
						line(graphics, right - 6, right, y, Color.WHITE);
						y += 3;
						break;
				}
			}
		}

		private int paintGraphs(Graphics2D graphics, int left, int right, int y)
		{
			boolean both = look.getGraphs() == GraphType.BOTH;
			int height = both ? 7 : 14;
			int middle = (left + right) / 2;
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			if (look.getGraphs() != GraphType.CURVE)
			{
				graphics.setColor(new Color(61, 220, 107, 50));
				graphics.fillRect(left, y, right - left + 1, height / 2);
				graphics.setColor(new Color(255, 90, 79, 50));
				graphics.fillRect(left, y + height / 2, right - left + 1, height - height / 2);
				graphics.setColor(SplitsPainter.AHEAD);
				graphics.drawLine(left, y + height / 2, middle, y + 1);
				graphics.setColor(SplitsPainter.BEHIND);
				graphics.drawLine(middle, y + 1, right, y + height - 2);
				y += height + 2;
			}
			if (look.getGraphs() != GraphType.GAP)
			{
				graphics.setColor(SplitsPainter.GOLD);
				graphics.drawLine(left, y + 3, middle, y + height - 1);
				graphics.drawLine(middle, y + height - 1, right, y + 2);
				graphics.setColor(SplitsPainter.AHEAD);
				graphics.drawLine(left, y, middle, y + height - 4);
				y += height + 2;
			}
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
			return y;
		}

		private static void line(Graphics2D graphics, int left, int right, int y, Color color)
		{
			graphics.setColor(color);
			graphics.drawLine(left, y, right, y);
		}
	}
}
