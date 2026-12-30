package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.FontManager;

/**
 * The parts of the timer to choose from, and below them a picture of the speedrun with those in use.
 */
class LookChooser extends JPanel
{
	private final JLabel title = new JLabel();
	private final LookParts parts;
	private final JPanel choice = new JPanel(new BorderLayout(0, 4));
	private final Picture picture = new Picture();
	/** What the picture was made of. */
	private List<Object> pictured = List.of();

	/**
	 * @param onChoose gets the look after a part was turned on or off
	 */
	LookChooser(Consumer<Look> onChoose)
	{
		super(new BorderLayout(0, 6));
		setOpaque(false);
		setBorder(new EmptyBorder(5, 6, 6, 6));
		setShared(false);
		title.setFont(FontManager.getRunescapeSmallFont());
		title.setForeground(Stone.DIMMED);
		choice.setOpaque(false);
		choice.add(title, BorderLayout.NORTH);

		parts = new LookParts(onChoose);
		choice.add(parts, BorderLayout.CENTER);
		add(choice, BorderLayout.NORTH);
		add(picture, BorderLayout.CENTER);
	}

	/** Puts other settings above the parts, in the same frame. */
	void addAbove(JComponent settings)
	{
		JPanel both = new JPanel(new BorderLayout(0, 6));
		both.setOpaque(false);
		both.add(settings, BorderLayout.NORTH);
		both.add(choice, BorderLayout.CENTER);
		add(both, BorderLayout.NORTH);
	}

	/**
	 * @param shared whether a change is for all speedruns
	 */
	void setShared(boolean shared)
	{
		title.setText(shared ? "Shown for every speedrun" : "Shown for this speedrun");
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		// Joined to the button that opens it.
		Stone.paintFlat((Graphics2D) graphics, getWidth(), getHeight(), false, false, true);
	}

	/**
	 * @param used the look in use, and the other options to show the picture with
	 * @param title the name of the speedrun
	 * @param names what its splits are called, or nothing for an example
	 */
	void show(RouteOptions used, String title, List<String> names)
	{
		Look current = used.getLook();
		List<Object> wanted = List.of(used, title, names);
		if (!wanted.equals(pictured))
		{
			pictured = wanted;
			picture.show(ExampleRun.still(title, names, SplitsView.EMPTY.withLook(current).withPluginOptions(used)));
		}
		parts.show(current);
	}

	/**
	 * The timer as it would be over the game, but smaller.
	 */
	private static class Picture extends JComponent
	{
		private static final double SCALE = 0.75;

		private SplitsView shown = SplitsView.EMPTY;

		private void show(SplitsView view)
		{
			shown = view;
			setPreferredSize(new Dimension(0, (int) Math.ceil(SplitsPainter.height(view, view.getLook().getSections()) * SCALE)));
			revalidate();
			repaint();
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			int width = (int) (getWidth() / SCALE);
			int height = SplitsPainter.height(shown, shown.getLook().getSections());
			if (width <= 0 || height <= 0)
			{
				return;
			}
			BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
			Graphics2D full = image.createGraphics();
			SplitsPainter.paint(full, shown, width, shown.getLook().getSections());
			full.dispose();
			Graphics2D copy = (Graphics2D) graphics.create();
			if (shown.getLook().isHidden())
			{
				copy.setComposite(OverlayPreview.HIDDEN);
			}
			copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			copy.drawImage(image, 0, 0, getWidth(), (int) (height * SCALE), null);
			copy.dispose();
		}
	}
}
