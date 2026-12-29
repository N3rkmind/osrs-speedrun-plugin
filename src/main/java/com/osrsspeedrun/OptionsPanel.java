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
 * Chooses the options of one speedrun.
 */
class OptionsPanel extends JPanel
{
	private final JComboBox<TimeFormat> timeFormat = createChoice(TimeFormat.values());
	private final JComboBox<SplitTimes> splitTimes = createChoice(SplitTimes.values());
	private final JComboBox<ComparisonSource> comparison = createChoice(ComparisonSource.values());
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

	static <T> JComboBox<T> createChoice(T[] values)
	{
		JComboBox<T> choice = new JComboBox<>();
		// Nothing chosen, so the settings decide.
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
				return super.getListCellRendererComponent(list, value == null ? "Default" : value, index, selected, focused);
			}
		});
		choice.setPreferredSize(new Dimension(120, choice.getPreferredSize().height));
		choice.setToolTipText("Default follows the plugin settings.");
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
