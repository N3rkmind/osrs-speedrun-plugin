package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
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
	private final JTextField name = new JTextField();
	private final JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
	private final JButton add = new JButton("+ Add an event");
	private final JButton save = new JButton("Save");
	/** Says what is still needed before the route can be saved. */
	private final JTextArea missing = createText("", SplitsPainter.GOLD);

	private final SpeedrunPanel.Controller controller;
	private final List<GameEvent> events = new ArrayList<>();
	/** Events picked from the menu that are not in the recording yet. */
	private final List<GameEvent> picked = new ArrayList<>();
	private final List<JCheckBox> boxes = new ArrayList<>();

	RecordingPanel(SpeedrunPanel.Controller controller)
	{
		super(new BorderLayout(0, 8));
		this.controller = controller;
		setOpaque(false);

		JPanel header = new JPanel(new BorderLayout(0, 8));
		header.setOpaque(false);
		header.add(new PageHeader("New speedrun", () -> controller.setRecording(false)), BorderLayout.NORTH);
		header.add(createText("Do your run once, or add its events yourself. The first one starts the timer, and the others are your splits.",
			ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.CENTER);
		add(header, BorderLayout.NORTH);

		list.setOpaque(false);
		// At the top, so that a short list does not stretch.
		JPanel top = new JPanel(new BorderLayout(0, 6));
		top.setOpaque(false);
		top.add(list, BorderLayout.NORTH);
		JPanel addRow = new JPanel(new BorderLayout());
		addRow.setOpaque(false);
		add.setFocusable(false);
		add.addActionListener(e -> createMenu().show(add, 0, add.getHeight()));
		addRow.add(add, BorderLayout.NORTH);
		top.add(addRow, BorderLayout.CENTER);
		add(top, BorderLayout.CENTER);

		save.setFocusable(false);
		save.addActionListener(e -> controller.save(name.getText().trim(), getKept()));

		JLabel nameLabel = new JLabel("Name");
		nameLabel.setForeground(Color.WHITE);
		JPanel nameRow = new JPanel(new BorderLayout(8, 0));
		nameRow.setOpaque(false);
		nameRow.add(nameLabel, BorderLayout.WEST);
		nameRow.add(name, BorderLayout.CENTER);

		JPanel footer = new JPanel(new BorderLayout(0, 8));
		footer.setOpaque(false);
		footer.add(nameRow, BorderLayout.NORTH);
		footer.add(missing, BorderLayout.CENTER);
		footer.add(save, BorderLayout.SOUTH);
		add(footer, BorderLayout.SOUTH);
	}

	private static JTextArea createText(String text, Color color)
	{
		JTextArea area = new JTextArea(text);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setEditable(false);
		area.setFocusable(false);
		area.setOpaque(false);
		area.setFont(FontManager.getRunescapeSmallFont());
		area.setForeground(color);
		return area;
	}

	private JPopupMenu createMenu()
	{
		JPopupMenu menu = new JPopupMenu();
		menu.add(createSubmenu("Moons of Peril", KnownEvents.getMoonEvents()));
		List<GameEvent> seen = controller.getSeenEvents();
		if (!seen.isEmpty())
		{
			menu.add(createSubmenu("Seen before", seen));
		}
		return menu;
	}

	private JMenu createSubmenu(String title, List<GameEvent> choices)
	{
		JMenu submenu = new JMenu(title);
		for (GameEvent event : choices)
		{
			JMenuItem item = new JMenuItem(event.getName());
			item.addActionListener(e ->
			{
				picked.add(event);
				controller.addToRecording(event);
			});
			submenu.add(item);
		}
		return submenu;
	}

	void clear()
	{
		name.setText("");
		events.clear();
		picked.clear();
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
			JCheckBox box = new JCheckBox(event.getName(), picked.remove(event) || isUsuallyKept(event));
			box.setToolTipText(event.getName());
			box.setForeground(Color.WHITE);
			box.setOpaque(false);
			box.setFocusable(false);
			events.add(event);
			boxes.add(box);
			list.add(box);
			revalidate();
		}
		nameEvents();

		String text = describeMissing(getKept().size(), name.getText().trim());
		if (!text.equals(missing.getText()))
		{
			missing.setText(text);
			revalidate();
		}
		save.setEnabled(text.isEmpty());
	}

	/** Writes what each kept event does in the new route in front of its name. */
	private void nameEvents()
	{
		int kept = 0;
		for (int i = 0; i < events.size(); i++)
		{
			String text = events.get(i).getName();
			if (boxes.get(i).isSelected())
			{
				text = (kept == 0 ? "Start: " : kept + ". ") + text;
				kept++;
			}
			if (!text.equals(boxes.get(i).getText()))
			{
				boxes.get(i).setText(text);
			}
		}
	}

	/**
	 * @return what the player still has to do before saving, or an empty text if nothing is missing
	 */
	static String describeMissing(int kept, String name)
	{
		if (kept == 0)
		{
			return "Play, or add an event, to choose what starts the timer.";
		}
		if (kept == 1)
		{
			return "That starts the timer. Now one more is needed, to be the end.";
		}
		return name.isEmpty() ? "Give it a name to save it." : "";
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
