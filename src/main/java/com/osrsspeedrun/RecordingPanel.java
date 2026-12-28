package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Rectangle;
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
import javax.swing.SwingUtilities;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

/**
 * Makes a new route: it lists what happens while the player does the run once, and the player keeps the events they want.
 */
class RecordingPanel extends JPanel
{
	private final JTextField name = new JTextField();
	private final JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
	private final JButton add = Stone.button("+ Add an event", this::openMenu);
	private final JButton save = Stone.button("Save", this::save);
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
		header.add(createText("Do your run once, or add its events yourself. For a course, begin at its first obstacle and do one lap.",
			Stone.DIMMED), BorderLayout.CENTER);
		add(header, BorderLayout.NORTH);

		list.setOpaque(false);
		// At the top, so that a short list does not stretch.
		JPanel top = new JPanel(new BorderLayout(0, 6));
		top.setOpaque(false);
		top.add(list, BorderLayout.NORTH);
		JPanel addRow = new JPanel(new BorderLayout());
		addRow.setOpaque(false);
		addRow.add(add, BorderLayout.NORTH);
		top.add(addRow, BorderLayout.CENTER);
		add(top, BorderLayout.CENTER);


		JLabel nameLabel = new JLabel("Name");
		nameLabel.setFont(FontManager.getRunescapeFont());
		nameLabel.setForeground(Color.WHITE);
		name.setBackground(Stone.GROOVE);
		name.setForeground(Color.WHITE);
		name.setCaretColor(Color.WHITE);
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

	private void openMenu()
	{
		createMenu().show(add, 0, add.getHeight());
	}

	private void save()
	{
		controller.save(name.getText().trim(), getKept());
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
			JMenuItem item = new JMenuItem(event.getLabel());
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
			dropClickBefore(event);
			JCheckBox box = new JCheckBox(event.getName(), picked.remove(event) || isUsuallyKept(event));
			box.setToolTipText(event.getLabel());
			box.setFont(FontManager.getRunescapeFont());
			box.setForeground(Color.WHITE);
			box.setOpaque(false);
			box.setFocusable(false);
			events.add(event);
			suggestName(event);
			boxes.add(box);
			list.add(box);
			revalidate();
			// Once it has its place, so that the newest event is in view.
			SwingUtilities.invokeLater(() -> add.scrollRectToVisible(new Rectangle(add.getSize())));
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
		int count = getKept().size();
		int kept = 0;
		for (int i = 0; i < events.size(); i++)
		{
			// The full name of a lap does not fit, and is in the tooltip.
			String text = events.get(i).getCategory() == GameEvent.Category.LAP ? "End of lap" : events.get(i).getName();
			if (boxes.get(i).isSelected())
			{
				text = (kept == 0 ? "Start: " : kept == count - 1 ? "Finish: " : kept + ". ") + text;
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

	/**
	 * Takes the click on an Agility obstacle off the list once it is passed, which is an event of its own.
	 */
	private void dropClickBefore(GameEvent event)
	{
		int last = events.size() - 1;
		boolean agility = event.equals(AgilityTraining.STARTED)
			|| event.getCategory() == GameEvent.Category.OBSTACLE
			|| event.getCategory() == GameEvent.Category.LAP;
		if (agility && last >= 0 && events.get(last).getCategory() == GameEvent.Category.INTERACTION)
		{
			boxes.get(last).setSelected(false);
			list.remove(boxes.get(last));
		}
	}

	private void suggestName(GameEvent event)
	{
		if (name.getText().isEmpty()
			&& (event.getCategory() == GameEvent.Category.LAP || event.getCategory() == GameEvent.Category.KILL_COUNT))
		{
			name.setText(event.getName().replaceFirst(" KC$", ""));
		}
	}

	private boolean isUsuallyKept(GameEvent event)
	{
		// Most runs need one start only, and nobody can plan on what drops.
		return getKept().isEmpty()
			|| event.getCategory() != GameEvent.Category.START && event.getCategory() != GameEvent.Category.COLLECTION_LOG
			&& !event.getName().startsWith("Take ");
	}

	List<GameEvent> getKept()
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
