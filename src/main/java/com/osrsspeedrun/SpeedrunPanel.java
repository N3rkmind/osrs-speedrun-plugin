package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The sidebar panel. It shows the same timer as the overlay.
 */
class SpeedrunPanel extends PluginPanel
{
	private static final int REFRESH_MILLIS = 50;

	private final Supplier<SplitsView> view;
	private final JLabel status = new JLabel();
	private final JButton reset = new JButton("Reset run");
	private final TimerView timerView = new TimerView();
	private final Timer refresh = new Timer(REFRESH_MILLIS, e -> refresh());

	SpeedrunPanel(Supplier<SplitsView> view, Runnable onReset, Runnable onSettings)
	{
		this.view = view;
		setLayout(new BorderLayout(0, 8));

		JLabel title = new JLabel("Speedrun Splits");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		add(title, BorderLayout.NORTH);
		add(timerView, BorderLayout.CENTER);

		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		reset.setFocusable(false);
		reset.addActionListener(e -> onReset.run());

		JButton settings = new JButton("Settings");
		settings.setFont(FontManager.getRunescapeBoldFont());
		settings.setPreferredSize(new Dimension(0, 40));
		settings.setFocusable(false);
		settings.addActionListener(e -> onSettings.run());

		JPanel footer = new JPanel(new BorderLayout(0, 8));
		footer.setOpaque(false);
		footer.add(status, BorderLayout.NORTH);
		footer.add(reset, BorderLayout.CENTER);
		footer.add(settings, BorderLayout.SOUTH);
		add(footer, BorderLayout.SOUTH);
		refresh();
	}

	@Override
	public void onActivate()
	{
		refresh();
		refresh.start();
	}

	@Override
	public void onDeactivate()
	{
		refresh.stop();
	}

	private void refresh()
	{
		SplitsView current = view.get();
		if (timerView.shown.getRows().size() != current.getRows().size())
		{
			timerView.revalidate();
		}
		timerView.shown = current;
		timerView.repaint();
		status.setText(describe(current.getPhase()));
		reset.setEnabled(current.getPhase() == MoonsRun.Phase.RUNNING);
	}

	private static String describe(MoonsRun.Phase phase)
	{
		switch (phase)
		{
			case RUNNING:
				return "Run in progress";
			case FINISHED:
				return "Finished. Enter a boss room to go again";
			default:
				return "Starts when you enter a boss room";
		}
	}

	private static class TimerView extends JComponent
	{
		private SplitsView shown = SplitsView.EMPTY;

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(0, SplitsPainter.height(shown) + GraphPainter.HEIGHT + SplitsPainter.DETAILS_HEIGHT);
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D copy = (Graphics2D) graphics.create();
			SplitsPainter.paint(copy, shown, getWidth());
			copy.translate(0, SplitsPainter.height(shown));
			GraphPainter.paint(copy, shown.getGraph(), getWidth());
			copy.translate(0, GraphPainter.HEIGHT);
			SplitsPainter.paintDetails(copy, shown, getWidth());
			copy.dispose();
		}
	}
}
