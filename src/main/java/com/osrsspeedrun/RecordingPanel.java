package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

/**
 * Makes a new route: it lists what happens while the player does the run once, and the player keeps the events they want.
 */
class RecordingPanel extends JPanel
{
	private final SpeedrunPanel.Controller controller;
	private final JTextField name = new JTextField();
	private final JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
	private final JButton save = new JButton("Save");

	private final List<GameEvent> events = new ArrayList<>();
	private final List<JCheckBox> boxes = new ArrayList<>();

	RecordingPanel(SpeedrunPanel.Controller controller)
	{
		super(new BorderLayout(0, 8));
		this.controller = controller;
		setOpaque(false);

		JTextArea help = new JTextArea("Do your run once. Each event appears below. Keep the ones you want: "
			+ "the first starts the timer, and the others are your splits, in this order.");
		help.setLineWrap(true);
		help.setWrapStyleWord(true);
		help.setEditable(false);
		help.setFocusable(false);
		help.setOpaque(false);
		help.setFont(FontManager.getRunescapeSmallFont());
		help.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		JLabel nameLabel = new JLabel("Name");
		nameLabel.setForeground(Color.WHITE);
		JPanel nameRow = new JPanel(new BorderLayout(8, 0));
		nameRow.setOpaque(false);
		nameRow.add(nameLabel, BorderLayout.WEST);
		nameRow.add(name, BorderLayout.CENTER);

		JPanel header = new JPanel(new BorderLayout(0, 8));
		header.setOpaque(false);
		header.add(help, BorderLayout.NORTH);
		header.add(nameRow, BorderLayout.SOUTH);
		add(header, BorderLayout.NORTH);

		list.setOpaque(false);
		// At the top, so that a short list does not stretch.
		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.add(list, BorderLayout.NORTH);
		add(top, BorderLayout.CENTER);

		save.setFocusable(false);
		save.addActionListener(e -> controller.save(name.getText().trim(), getKept()));
		JButton cancel = new JButton("Cancel");
		cancel.setFocusable(false);
		cancel.addActionListener(e -> controller.setRecording(false));

		JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
		buttons.setOpaque(false);
		buttons.add(cancel);
		buttons.add(save);
		add(buttons, BorderLayout.SOUTH);
	}

	void clear()
	{
		name.setText("");
		events.clear();
		boxes.clear();
		list.removeAll();
	}

	/**
	 * Adds the events that happened since the last call.
	 */
	void show(List<GameEvent> recording)
	{
		for (GameEvent event : recording.subList(events.size(), recording.size()))
		{
			JCheckBox box = new JCheckBox(event.getName(), isUsuallyKept(event));
			box.setToolTipText(event.getName());
			box.setForeground(Color.WHITE);
			box.setOpaque(false);
			box.setFocusable(false);
			events.add(event);
			boxes.add(box);
			list.add(box);
			revalidate();
		}
		save.setEnabled(!name.getText().trim().isEmpty() && getKept().size() >= 2);
	}

	private boolean isUsuallyKept(GameEvent event)
	{
		// Most runs need one start only, and nobody can plan on a collection log item.
		return events.isEmpty()
			|| event.getCategory() != GameEvent.Category.START && event.getCategory() != GameEvent.Category.COLLECTION_LOG;
	}

	private List<GameEvent> getKept()
	{
		List<GameEvent> kept = new ArrayList<>();
		for (int i = 0; i < events.size(); i++)
		{
			if (boxes.get(i).isSelected())
			{
				kept.add(events.get(i));
			}
		}
		return kept;
	}
}
