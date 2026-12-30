package com.osrsspeedrun;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.Timer;
import net.runelite.client.ui.FontManager;

/**
 * Chooses how many of the last runs of a speedrun to keep. Where that erases runs, the knob holds on to each of them, and what
 * goes is red until the mouse is released.
 */
class RunsSlider extends JComponent
{
	static final int MIN = 1;
	static final int MAX = Records.MAX_HISTORY;

	/** How far to pull for each run that is erased, much further than for one that is not there yet. */
	static final int PULL = 18;

	/** Between the edge and the middle of the knob at either end. */
	private static final int MARGIN = 12;
	private static final int TRACK = 27;
	private static final int KNOB = 12;
	/** How far the knob gives way before it lets go of a run. */
	private static final int GIVE = 4;
	private static final int FADE_MILLIS = 600;
	private static final int FRAME_MILLIS = 30;

	private int value = MIN;
	private boolean dragging;
	/** How many runs there are to erase. */
	private int saved;

	/** Below this many, runs are erased. It stays the same during a drag. */
	private int floor;
	/** Where the pull on the first run to erase begins. */
	private int anchor;
	/** How far the next run is pulled out, from 0 to 1. */
	private double pulled;

	/** The end of what was just erased, and when that was. */
	private int erasedTo;
	private long erasedAt;
	private final Timer fade = new Timer(FRAME_MILLIS, e -> fade());

	/**
	 * @param onChoose gets the number once the mouse is released
	 */
	RunsSlider(IntConsumer onChoose)
	{
		setPreferredSize(new Dimension(0, 38));
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		setToolTipText("How many of your last runs to keep and to use for the average. Older ones are erased, but never your best");
		MouseAdapter mouse = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				fade.stop();
				dragging = true;
				floor = Math.min(saved, value);
				// A click alone never erases: the pull starts where the mouse is.
				anchor = Math.min(e.getX(), positionOf(floor));
				move(e.getX());
			}

			@Override
			public void mouseDragged(MouseEvent e)
			{
				move(e.getX());
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (!dragging)
				{
					return;
				}
				dragging = false;
				pulled = 0;
				if (value < floor)
				{
					erasedTo = floor;
					erasedAt = System.nanoTime();
					saved = value;
					fade.start();
				}
				repaint();
				onChoose.accept(value);
			}
		};
		addMouseListener(mouse);
		addMouseMotionListener(mouse);
	}

	private void move(int x)
	{
		if (x < anchor && floor > MIN)
		{
			double runs = Math.min(floor - MIN, (anchor - x) / (double) PULL);
			value = floor - (int) runs;
			pulled = runs - (int) runs;
		}
		else
		{
			double part = (x - MARGIN) / (double) Math.max(1, getWidth() - 2 * MARGIN);
			value = Math.max(Math.max(MIN, floor), Math.min(MAX, MIN + (int) Math.round(part * (MAX - MIN))));
			pulled = 0;
		}
		repaint();
	}

	private int positionOf(int runs)
	{
		// The setting of the plugin can be higher than what fits here.
		return MARGIN + (getWidth() - 2 * MARGIN) * (Math.min(MAX, runs) - MIN) / (MAX - MIN);
	}

	private void fade()
	{
		if (getFade() <= 0)
		{
			fade.stop();
		}
		repaint();
	}

	/**
	 * @return how much is left of the red bar of what was just erased, from 1 to 0
	 */
	private double getFade()
	{
		return Math.max(0, 1 - (System.nanoTime() - erasedAt) / 1e6 / FADE_MILLIS);
	}

	void show(int runs)
	{
		// The page is updated every game tick, also while the player drags and before the choice is saved.
		if (!dragging && !fade.isRunning() && runs != value)
		{
			value = runs;
			repaint();
		}
	}

	/**
	 * @param saved how many runs the speedrun has
	 */
	void setSaved(int saved)
	{
		if (!dragging && !fade.isRunning())
		{
			this.saved = saved;
		}
	}

	@Override
	public void removeNotify()
	{
		fade.stop();
		super.removeNotify();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D graphics = (Graphics2D) g.create();
		int erased = dragging ? Math.max(0, floor - value) : 0;
		boolean pulling = erased > 0 || pulled > 0;
		graphics.setFont(FontManager.getRunescapeSmallFont());
		SplitsPainter.drawLeft(graphics, erased == 0 ? "Runs to keep" : erased == 1 ? "Erases 1 run" : "Erases " + erased + " runs", MARGIN - KNOB / 2, 13,
			erased == 0 ? Stone.DIMMED : SplitsPainter.BEHIND);
		SplitsPainter.drawRight(graphics, value == 1 ? "Last one" : "Last " + value, getWidth() - MARGIN + KNOB / 2, 13, Color.WHITE);

		int knob = positionOf(value) - (int) Math.round(GIVE * pulled);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(Stone.GROOVE);
		graphics.fillRoundRect(MARGIN - 2, TRACK - 2, getWidth() - 2 * MARGIN + 4, 4, 4, 4);
		if (pulling)
		{
			paintErased(graphics, knob, positionOf(floor), 1);
		}
		else if (fade.isRunning())
		{
			double left = getFade();
			paintErased(graphics, knob, knob + (int) ((positionOf(erasedTo) - knob) * left), left);
		}
		graphics.setColor(Stone.ORANGE);
		graphics.fillRoundRect(MARGIN - 2, TRACK - 2, Math.max(0, knob - MARGIN + 2), 4, 4, 4);
		graphics.setColor(pulling ? SplitsPainter.BEHIND : Stone.ORANGE);
		graphics.fillOval(knob - KNOB / 2, TRACK - KNOB / 2, KNOB, KNOB);
		graphics.dispose();
	}

	private static void paintErased(Graphics2D graphics, int from, int to, double strength)
	{
		Color red = SplitsPainter.BEHIND;
		graphics.setColor(new Color(red.getRed(), red.getGreen(), red.getBlue(), (int) (70 * strength)));
		graphics.fillRoundRect(from, TRACK - 5, to - from + 3, 10, 8, 8);
		graphics.setColor(new Color(red.getRed(), red.getGreen(), red.getBlue(), (int) (255 * strength)));
		graphics.fillRoundRect(from, TRACK - 2, to - from + 2, 4, 4, 4);
	}
}
