package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.JButton;
import javax.swing.JPanel;
import lombok.Getter;
import net.runelite.client.ui.FontManager;

/**
 * The settings of one speedrun in short, next to an eye. A click opens them: a square for each, where a click goes on to the next
 * choice, then the parts of the timer and a picture of what all of it gives.
 */
class OptionTiles extends JPanel
{
	private static final int SIZE = 72;

	private final Summary summary = new Summary(this::toggle);
	private final LookChooser looks;
	/** What everything in use comes to. */
	private RouteOptions used = SplitsView.EMPTY.getPluginOptions();
	private final Tile timeFormat;
	private final Tile splitTimes;
	private final Tile comparison;
	private final RunsSlider runs;
	/** How many runs there are for the average so far. */
	private int finished = Records.MAX_HISTORY;
	/** What the player chose for this speedrun, where anything not chosen is null. */
	private RouteOptions chosen = RouteOptions.DEFAULT;
	/** The settings of the plugin, for what was not chosen. */
	private RouteOptions plugin = SplitsView.EMPTY.getPluginOptions();

	/**
	 * @param onChange called when the player chooses something
	 * @param onChooseLook gets the look after a part of it was turned on or off
	 */
	OptionTiles(Consumer<RouteOptions> onChange, Consumer<Look> onChooseLook)
	{
		super(new BorderLayout());
		setOpaque(false);
		looks = new LookChooser(onChooseLook);
		timeFormat = new Tile(Icons.Symbol.CLOCK, "Count in", "Show times in minutes and seconds, or in game ticks", () -> onChange.accept(chosen.withTimeFormat(
			next(TimeFormat.values(), chosen.getTimeFormat(), plugin.getTimeFormat()))));
		splitTimes = new Tile(Icons.Symbol.SPLITS, "Split times", "Show the time since the start, or how long each split took alone", () -> onChange.accept(chosen.withSplitTimes(
			next(SplitTimes.values(), chosen.getSplitTimes(), plugin.getSplitTimes()))));
		comparison = new Tile(Icons.Symbol.BARS, "Compare to", "What your splits are compared with, from the next run on", () -> onChange.accept(chosen.withComparison(
			next(ComparisonSource.values(), chosen.getComparison(), plugin.getComparison()))));
		JPanel row = new JPanel(new GridLayout(1, 0, 3, 0));
		row.setOpaque(false);
		row.add(timeFormat);
		row.add(splitTimes);
		row.add(comparison);
		runs = new RunsSlider(count -> onChange.accept(chosen.withRuns(plugin.getRuns() != null && plugin.getRuns() == count ? null : Integer.valueOf(count))));
		JPanel settings = new JPanel(new BorderLayout(0, 4));
		settings.setOpaque(false);
		settings.add(row, BorderLayout.NORTH);
		settings.add(runs, BorderLayout.CENTER);
		looks.addAbove(settings);
		looks.setVisible(false);
		add(summary, BorderLayout.NORTH);
		add(looks, BorderLayout.CENTER);
		show(chosen, plugin);
	}

	private void toggle()
	{
		setOpen(!looks.isVisible());
	}

	private void setOpen(boolean open)
	{
		looks.setVisible(open);
		summary.setSelected(open);
		revalidate();
		repaint();
	}

	void close()
	{
		setOpen(false);
	}

	/**
	 * @param shared whether the parts are those of all speedruns, and not of this one alone
	 */
	void setLookShared(boolean shared)
	{
		looks.setShared(shared);
	}

	/**
	 * @param finished how many runs there are, or null if the speedrun does not exist yet
	 */
	void setFinished(@Nullable Integer finished)
	{
		this.finished = finished == null ? Records.MAX_HISTORY : finished;
		runs.setSaved(finished == null ? 0 : finished);
		summarize();
	}

	private void summarize()
	{
		int averaged = used.getRuns() == null ? 0 : Math.min(finished, used.getRuns());
		List<String> lines = new ArrayList<>();
		String times = shorten(used.getSplitTimes());
		lines.add(used.getTimeFormat() == TimeFormat.TICKS ? times + ", in ticks" : times);
		lines.add(used.getComparison() == ComparisonSource.AVERAGE && averaged > 1
			? "Average of last " + averaged : used.getComparison().toString());
		lines.add(used.getLook().isHidden() ? "Hidden" : used.getLook().count() + " of " + Look.Part.values().length + " parts shown");
		summary.show(lines);
	}

	private static String shorten(SplitTimes splitTimes)
	{
		return splitTimes == SplitTimes.TOTAL ? "Since start" : "Each split";
	}

	/** See {@link LookChooser#show}. */
	void showLook(RouteOptions used, String title, List<String> names)
	{
		this.used = used;
		summarize();
		looks.show(used, title, names);
	}

	private static <T> T used(@Nullable T chosen, T plugin)
	{
		return chosen == null ? plugin : chosen;
	}

	/**
	 * @return the choice after the one in use, or null if that is the one of the plugin, so that it follows the plugin again
	 */
	@Nullable
	private static <T extends Enum<T>> T next(T[] values, @Nullable T chosen, T plugin)
	{
		T next = values[(used(chosen, plugin).ordinal() + 1) % values.length];
		return next == plugin ? null : next;
	}

	void show(RouteOptions chosen, RouteOptions plugin)
	{
		this.chosen = chosen;
		this.plugin = plugin;
		timeFormat.setText(used(chosen.getTimeFormat(), plugin.getTimeFormat()).toString());
		splitTimes.setText(shorten(used(chosen.getSplitTimes(), plugin.getSplitTimes())));
		comparison.setText(used(chosen.getComparison(), plugin.getComparison()).toString());
		runs.show(used(chosen.getRuns(), plugin.getRuns()));
	}

	/** An eye, and next to it all that is in use, one below the other. */
	static class Summary extends JButton
	{
		private static final int HEIGHT = 58;
		private static final int LINE_HEIGHT = 15;
		private static final int CIRCLE = 46;
		private static final List<Icons.Symbol> SYMBOLS = List.of(Icons.Symbol.CLOCK, Icons.Symbol.BARS, Icons.Symbol.WINDOW);

		@Getter
		private List<String> lines = List.of();

		private Summary(Runnable onClick)
		{
			setToolTipText("How this speedrun is shown. Click to change it");
			setPreferredSize(new Dimension(0, HEIGHT));
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusable(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addActionListener(e -> onClick.run());
		}

		private void show(List<String> lines)
		{
			if (!lines.equals(this.lines))
			{
				this.lines = lines;
				repaint();
			}
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D graphics = (Graphics2D) g.create();
			// Opened, it is one block with the settings under it.
			Stone.paintFlat(graphics, getWidth(), getHeight(), getModel().isRollover(), true, !isSelected());
			Stone.paintArrow(graphics, getWidth() - 19, getHeight() / 2, isSelected());
			int circleTop = (getHeight() - CIRCLE) / 2;
			Stone.paintCircle(graphics, 8, circleTop, CIRCLE);
			Icons.EYE.paintIcon(this, graphics, 8 + (CIRCLE - Icons.EYE.getIconWidth()) / 2, circleTop + (CIRCLE - Icons.EYE.getIconHeight()) / 2);
			graphics.setFont(FontManager.getRunescapeSmallFont());
			int top = (getHeight() - LINE_HEIGHT * lines.size()) / 2 + 1;
			for (int i = 0; i < lines.size(); i++)
			{
				SYMBOLS.get(i).paint(graphics, 68, top + 1, 11);
				String line = SplitsPainter.fit(graphics, lines.get(i), getWidth() - 110);
				SplitsPainter.drawLeft(graphics, line, 86, top + 11, isSelected() ? Stone.ORANGE : Color.WHITE);
				top += LINE_HEIGHT;
			}
			graphics.dispose();
		}
	}

	private static class Tile extends JButton
	{
		private static final int CIRCLE = 34;
		private static final int SYMBOL = 18;

		private final Icons.Symbol symbol;
		private final String title;

		private Tile(Icons.Symbol symbol, String title, String tooltip, Runnable onClick)
		{
			this.symbol = symbol;
			this.title = title;
			setName(title);
			setToolTipText(tooltip + ". Click to change");
			setPreferredSize(new Dimension(0, SIZE));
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
			if (getModel().isRollover())
			{
				Stone.paintFlat(graphics, getWidth(), getHeight(), true);
			}
			Stone.paintCircle(graphics, (getWidth() - CIRCLE) / 2, 4, CIRCLE);
			symbol.paint(graphics, (getWidth() - SYMBOL) / 2, 4 + (CIRCLE - SYMBOL) / 2, SYMBOL);
			graphics.setFont(FontManager.getRunescapeSmallFont());
			drawCentered(graphics, getText(), 53, Color.WHITE);
			drawCentered(graphics, title, 67, Stone.DIMMED);
			graphics.dispose();
		}

		private void drawCentered(Graphics2D graphics, String text, int baseline, Color color)
		{
			String fitting = SplitsPainter.fit(graphics, text, getWidth() - 2);
			SplitsPainter.drawLeft(graphics, fitting, (getWidth() - graphics.getFontMetrics().stringWidth(fitting)) / 2, baseline, color);
		}
	}
}
