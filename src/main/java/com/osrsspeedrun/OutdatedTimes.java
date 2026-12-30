package com.osrsspeedrun;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.JComponent;
import net.runelite.client.ui.FontManager;

/**
 * The best run of each earlier version of a speedrun, newest first. A click on one shows its splits.
 */
class OutdatedTimes extends JComponent
{
	private static final int HEADER = 24;
	private static final int LINE = 15;
	/** A run can have many more splits than anyone would read here. */
	private static final int MAX_LINES = 15;

	private List<Records.Outdated> shown = List.of();
	private TimeFormat format = TimeFormat.TIME;
	/** The version whose splits are shown, or 0. */
	private int opened;

	OutdatedTimes()
	{
		setVisible(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		setToolTipText("From before an update changed the splits, so new runs are not compared with it. Click to see the splits");
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				click(e.getY());
			}
		});
	}

	void show(List<Records.Outdated> outdated, TimeFormat format)
	{
		if (outdated.equals(shown) && format == this.format)
		{
			return;
		}
		shown = outdated;
		this.format = format;
		opened = 0;
		setVisible(!outdated.isEmpty());
		revalidate();
		repaint();
	}

	private void click(int y)
	{
		int top = 0;
		for (int i = shown.size() - 1; i >= 0; i--)
		{
			Records.Outdated old = shown.get(i);
			if (y >= top && y < top + HEADER)
			{
				opened = opened == old.getVersion() ? 0 : old.getVersion();
				revalidate();
				repaint();
				return;
			}
			top += getHeight(old);
		}
	}

	private int getHeight(Records.Outdated old)
	{
		return HEADER + (old.getVersion() == opened ? 6 + LINE * Math.min(MAX_LINES, old.getPersonalBest().size()) : 0);
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(0, shown.stream().mapToInt(this::getHeight).sum());
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D graphics = (Graphics2D) g.create();
		graphics.setFont(FontManager.getRunescapeSmallFont());
		for (int i = shown.size() - 1; i >= 0; i--)
		{
			Records.Outdated old = shown.get(i);
			int height = getHeight(old);
			Stone.paintCard(graphics, 0, 0, getWidth(), height - 2);
			List<Split> run = old.getPersonalBest();
			SplitsPainter.drawLeft(graphics, "v" + old.getVersion() + " best", 8, 16, Stone.DIMMED);
			SplitsPainter.drawLeft(graphics, "Outdated", 58, 16, SplitsPainter.BEHIND);
			SplitsPainter.drawRight(graphics, format.ticks(run.get(run.size() - 1).getTicks()), getWidth() - 8, 16, Color.WHITE);
			if (old.getVersion() == opened)
			{
				paintSplits(graphics, run);
			}
			graphics.translate(0, height);
		}
		graphics.dispose();
	}

	private void paintSplits(Graphics2D graphics, List<Split> run)
	{
		int lines = Math.min(MAX_LINES, run.size());
		for (int i = 0; i < lines; i++)
		{
			int baseline = HEADER + LINE * i + 11;
			if (i == lines - 1 && lines < run.size())
			{
				SplitsPainter.drawLeft(graphics, "... and " + (run.size() - i) + " more", 8, baseline, Stone.DIMMED);
				return;
			}
			Split split = run.get(i);
			SplitsPainter.drawLeft(graphics, SplitsPainter.fit(graphics, getName(split), getWidth() - 74), 8, baseline, Stone.DIMMED);
			SplitsPainter.drawRight(graphics, split.isMissed() ? "-" : format.ticks(split.getTicks()), getWidth() - 8, baseline, Stone.DIMMED);
		}
	}

	/** The route no longer has this step, but its id ends with the name of its event. */
	private static String getName(Split split)
	{
		String[] parts = split.getStep().split(":", 3);
		return parts[parts.length - 1];
	}
}
