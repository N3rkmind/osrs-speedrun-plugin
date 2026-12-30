package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.Consumer;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

/**
 * Chooses the settings of one speedrun, which come before those of the plugin.
 */
class OptionsPanel extends JPanel
{
	static final String TITLE = "Speedrun settings";
	private static final String FOLLOWS_PLUGIN = "Plugin setting";

	private final JComboBox<TimeFormat> timeFormat = createSetting(TimeFormat.values());
	private final JComboBox<SplitTimes> splitTimes = createSetting(SplitTimes.values());
	private final JComboBox<ComparisonSource> comparison = createSetting(ComparisonSource.values());
	private boolean showing;

	/**
	 * @param onChange called when the player chooses something
	 */
	OptionsPanel(Consumer<RouteOptions> onChange)
	{
		super(new DynamicGridLayout(0, 1, 0, 4));
		setOpaque(false);
		addRow("Count in", timeFormat, onChange);
		addRow("Split times", splitTimes, onChange);
		addRow("Compare with", comparison, onChange);
	}

	static JLabel createHeading()
	{
		JLabel heading = new JLabel(TITLE);
		heading.setFont(FontManager.getRunescapeBoldFont());
		heading.setForeground(Stone.ORANGE);
		heading.setToolTipText("What this speedrun is shown with, whatever the plugin settings say.");
		return heading;
	}

	private static <T> JComboBox<T> createSetting(T[] values)
	{
		JComboBox<T> choice = createChoice(FOLLOWS_PLUGIN, values);
		choice.setToolTipText("\"" + FOLLOWS_PLUGIN + "\" uses what is chosen in the settings of the plugin.");
		return choice;
	}

	/**
	 * @param none what to call it when nothing is chosen
	 */
	static <T> JComboBox<T> createChoice(String none, T[] values)
	{
		JComboBox<T> choice = new JComboBox<>();
		choice.addItem(null);
		for (T value : values)
		{
			choice.addItem(value);
		}
		choice.setFont(FontManager.getRunescapeSmallFont());
		choice.setBackground(Stone.GROOVE);
		choice.setForeground(Color.WHITE);
		choice.setFocusable(false);
		choice.setRenderer(new DefaultListCellRenderer()
		{
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused)
			{
				return super.getListCellRendererComponent(list, value == null ? none : value, index, selected, focused);
			}
		});
		choice.setPreferredSize(new Dimension(120, choice.getPreferredSize().height));
		return choice;
	}

	private void addRow(String name, JComboBox<?> choice, Consumer<RouteOptions> onChange)
	{
		add(createRow(name, choice));
		choice.addActionListener(e ->
		{
			if (!showing)
			{
				onChange.accept(getOptions());
			}
		});
	}

	static JPanel createRow(String name, JComboBox<?> choice)
	{
		JLabel label = new JLabel(name);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(Stone.DIMMED);
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setOpaque(false);
		row.add(label, BorderLayout.CENTER);
		row.add(choice, BorderLayout.EAST);
		return row;
	}

	RouteOptions getOptions()
	{
		return new RouteOptions((TimeFormat) timeFormat.getSelectedItem(), (SplitTimes) splitTimes.getSelectedItem(),
			(ComparisonSource) comparison.getSelectedItem());
	}

	void show(RouteOptions options)
	{
		if (options.equals(getOptions()))
		{
			return;
		}
		showing = true;
		timeFormat.setSelectedItem(options.getTimeFormat());
		splitTimes.setSelectedItem(options.getSplitTimes());
		comparison.setSelectedItem(options.getComparison());
		showing = false;
	}
}
