package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.ImageUtil;

/**
 * Makes a new route: it lists what happens while the player does the run once. Then the player stops the recording and keeps
 * the events they want. A route made before is edited the same way, without doing the run again.
 */
class RecordingPanel extends JPanel
{
	private static final String PLAYING = "Do your run once, then stop the recording to choose its events. For a course, begin at its first obstacle and do one lap.";
	private static final String CHOOSING = "Tick the events to keep. The first starts the timer, the flag marks the one that ends it. "
		+ "Each one after the first ends a split. Type in the box under it to name that split.";
	private static final int ICON_SIZE = 18;
	/** Puts the name of a split under that of its event. */
	private static final int NAME_INDENT = 46;

	private final PageHeader title;
	private final JTextArea explanation = createText(PLAYING, Stone.DIMMED);
	private final JButton pause = Stone.redButton("Stop recording", this::togglePaused);
	private final JPanel choices = new JPanel(new BorderLayout(0, 8));
	private final JPanel fixRow = new JPanel(new GridLayout(1, 0, 6, 0));
	private final JPanel nameRow = new JPanel(new BorderLayout(8, 0));
	private final JTextField name = new JTextField();
	private final JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
	private final JButton add = Stone.button("+ Add an event", this::openMenu);
	private final JButton undo = Stone.button("Undo last", this::undo);
	private final JButton restart = Stone.redButton("Reset", this::restart);
	private final OptionsPanel options = new OptionsPanel(chosen ->
	{
	});
	private final JButton save = Stone.button("Save", this::save);
	/** Says what is still needed before the route can be saved. */
	private final JTextArea missing = createText("", SplitsPainter.GOLD);

	private final SpeedrunPanel.Controller controller;
	private final BiConsumer<RecordedEvent, Consumer<BufferedImage>> icons;
	private final List<Row> rows = new ArrayList<>();
	private boolean paused;
	/** The events the usual names of the splits were last made for. */
	private List<GameEvent> named = List.of();
	/** The events of the speedrun being edited, or null for a new one. */
	@Nullable
	private List<String> before;

	/**
	 * One event: whether it is kept, its icon and name, and what it does in the new speedrun.
	 */
	private static class Row extends JPanel
	{
		private final JCheckBox box = new JCheckBox();
		private final JLabel label = new JLabel();
		private final JLabel mark = new JLabel("", SwingConstants.RIGHT);
		private final NameField splitName = new NameField();
		private final JPanel splitNameRow = new JPanel(new BorderLayout());
		private RecordedEvent line;

		private Row(RecordedEvent line, boolean kept)
		{
			super(new BorderLayout(4, 0));
			setOpaque(false);
			box.setSelected(kept);
			box.setOpaque(false);
			box.setFocusable(false);
			label.setFont(FontManager.getRunescapeFont());
			// Room for the icon, so that the names stay aligned without one.
			label.setIcon(new ImageIcon(new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB)));
			label.addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					box.doClick(0);
				}
			});
			mark.setFont(FontManager.getRunescapeSmallFont());
			mark.setForeground(Stone.ORANGE);
			mark.setPreferredSize(new Dimension(22, ICON_SIZE));
			add(box, BorderLayout.WEST);
			add(label, BorderLayout.CENTER);
			add(mark, BorderLayout.EAST);
			splitName.setText(line.getSplitName() == null ? "" : line.getSplitName());
			splitName.setToolTipText("What to call the split that ends here. Leave it empty for the usual name.");
			splitNameRow.setOpaque(false);
			splitNameRow.setBorder(new EmptyBorder(0, NAME_INDENT, 4, 0));
			splitNameRow.setVisible(false);
			splitNameRow.add(splitName, BorderLayout.CENTER);
			add(splitNameRow, BorderLayout.SOUTH);
			setLine(line);
		}

		private void setLine(RecordedEvent line)
		{
			this.line = line;
			GameEvent event = line.getEvent();
			// The full name of a lap does not fit, and is in the tooltip.
			String text = event.getCategory() == GameEvent.Category.LAP ? "End of lap" : event.getShortName();
			label.setText(line.getTimes() > 1 ? text + " x" + line.getTimes() : text);
			label.setToolTipText(event.getLabel() + (line.getTimes() > 1 ? ", " + line.getTimes() + " times. The first one counts." : ""));
		}

		/**
		 * @return the line with what the player chose
		 */
		private RecordedEvent getChosen()
		{
			String text = splitName.getText().trim();
			return line.withKept(box.isSelected()).withSplitName(text.isEmpty() ? null : text);
		}

		private void setIcon(BufferedImage icon)
		{
			// Items are larger than their row.
			boolean large = icon.getWidth() > ICON_SIZE || icon.getHeight() > ICON_SIZE;
			BufferedImage fitting = large ? ImageUtil.resizeImage(icon, ICON_SIZE, ICON_SIZE, true) : icon;
			label.setIcon(new ImageIcon(ImageUtil.resizeCanvas(fitting, ICON_SIZE, ICON_SIZE)));
		}

		private void setMark(String text, @Nullable ImageIcon icon)
		{
			label.setForeground(box.isSelected() ? Color.WHITE : SplitsPainter.DIMMED);
			if (!text.equals(mark.getText()))
			{
				mark.setText(text);
			}
			mark.setIcon(icon);
		}
	}

	/**
	 * @param icons finds the icon of an event, and passes it on later if there is one
	 */
	RecordingPanel(SpeedrunPanel.Controller controller, BiConsumer<RecordedEvent, Consumer<BufferedImage>> icons)
	{
		super(new BorderLayout(0, 8));
		this.controller = controller;
		this.icons = icons;
		title = new PageHeader("New speedrun", () -> controller.setRecording(false));
		setOpaque(false);

		JPanel header = new JPanel(new BorderLayout(0, 8));
		header.setOpaque(false);
		JPanel heading = new JPanel(new BorderLayout(0, 8));
		heading.setOpaque(false);
		heading.add(title, BorderLayout.NORTH);
		heading.add(nameRow, BorderLayout.SOUTH);
		header.add(heading, BorderLayout.NORTH);
		header.add(explanation, BorderLayout.CENTER);
		header.add(pause, BorderLayout.SOUTH);
		add(header, BorderLayout.NORTH);

		list.setOpaque(false);
		// At the top, so that a short list does not stretch.
		JPanel top = new JPanel(new BorderLayout(0, 6));
		top.setOpaque(false);
		top.add(list, BorderLayout.NORTH);
		JPanel addRow = new JPanel(new BorderLayout(0, 6));
		addRow.setOpaque(false);
		addRow.add(add, BorderLayout.NORTH);
		fixRow.setOpaque(false);
		undo.setToolTipText("Takes the last event off the list.");
		restart.setToolTipText("Empties the list and keeps recording. The name stays.");
		fixRow.add(undo);
		fixRow.add(restart);
		addRow.add(fixRow, BorderLayout.SOUTH);
		top.add(addRow, BorderLayout.CENTER);
		add(top, BorderLayout.CENTER);

		JLabel nameLabel = new JLabel("Name");
		nameLabel.setFont(FontManager.getRunescapeFont());
		nameLabel.setForeground(Color.WHITE);
		name.setBackground(Stone.GROOVE);
		name.setForeground(Color.WHITE);
		name.setCaretColor(Color.WHITE);
		nameRow.setOpaque(false);
		nameRow.setVisible(false);
		nameRow.add(nameLabel, BorderLayout.WEST);
		nameRow.add(name, BorderLayout.CENTER);

		choices.setOpaque(false);
		choices.setVisible(false);
		JPanel details = new JPanel(new BorderLayout(0, 8));
		details.setOpaque(false);
		details.add(OptionsPanel.createHeading(), BorderLayout.NORTH);
		details.add(options, BorderLayout.CENTER);
		choices.add(details, BorderLayout.NORTH);
		choices.add(missing, BorderLayout.CENTER);
		choices.add(save, BorderLayout.SOUTH);
		add(choices, BorderLayout.SOUTH);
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
		controller.save(name.getText().trim(), getLines(), options.getOptions());
	}

	/**
	 * @return all events with what the player chose for them
	 */
	List<RecordedEvent> getLines()
	{
		return rows.stream().map(Row::getChosen).collect(Collectors.toList());
	}

	private void togglePaused()
	{
		controller.setRecordingPaused(!paused);
	}

	private void undo()
	{
		controller.undoRecording();
	}

	private void restart()
	{
		controller.setRecording(true);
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
			item.addActionListener(e -> controller.addToRecording(event));
			submenu.add(item);
		}
		return submenu;
	}

	/**
	 * Makes room for a new speedrun.
	 */
	void clear()
	{
		title.setTitle("New speedrun");
		name.setText("");
		options.show(RouteOptions.DEFAULT);
		before = null;
		rows.clear();
		named = List.of();
		list.removeAll();
		pause.setVisible(true);
		fixRow.setVisible(true);
	}

	/**
	 * Shows the name and the options of the speedrun to change. Its events come with {@link #show}.
	 */
	void edit(Route route, RouteOptions chosen)
	{
		title.setTitle("Edit speedrun");
		name.setText(route.getName());
		options.show(chosen);
		before = RouteDetails.keys(route.getEvents());
		// The run is over, so what the player does now has no place in it.
		pause.setVisible(false);
		// Its events are saved already. Unticking one is how to leave it out.
		fixRow.setVisible(false);
	}

	/**
	 * Adds the events that happened since the last call, and removes those that were taken back.
	 */
	void show(Recording.View recording)
	{
		List<RecordedEvent> lines = recording.getLines();
		int same = 0;
		while (same < rows.size() && same < lines.size() && isSame(rows.get(same).line, lines.get(same)))
		{
			Row row = rows.get(same);
			if (row.line.getTimes() != lines.get(same).getTimes())
			{
				row.setLine(lines.get(same));
			}
			same++;
		}
		while (rows.size() > same)
		{
			list.remove(rows.remove(rows.size() - 1));
			revalidate();
			repaint();
		}
		undo.setEnabled(!lines.isEmpty());
		restart.setEnabled(!lines.isEmpty());

		for (RecordedEvent line : lines.subList(rows.size(), lines.size()))
		{
			GameEvent event = line.getEvent();
			Row row = new Row(line, line.getKept() == null ? isUsuallyKept(event) : line.isKept());
			icons.accept(line, row::setIcon);
			rows.add(row);
			suggestName(event);
			list.add(row);
			revalidate();
			if (before == null)
			{
				// Once it has its place, so that the newest event is in view.
				SwingUtilities.invokeLater(() -> undo.scrollRectToVisible(new Rectangle(undo.getSize())));
			}
		}
		showPaused(recording);
		markEvents();
		nameSplits();

		String text = describeMissing(getKept().size(), name.getText().trim());
		save.setEnabled(text.isEmpty());
		if (text.isEmpty() && recording.isVersioned() && !RouteDetails.keys(getKept()).equals(before))
		{
			text = "This speedrun has times, so it stays as it is. Saving makes a new version with its own times.";
		}
		if (!text.equals(missing.getText()))
		{
			missing.setText(text);
			revalidate();
		}
	}

	private static boolean isSame(RecordedEvent one, RecordedEvent other)
	{
		return one.getNumber() == other.getNumber() && one.getEvent().equals(other.getEvent());
	}

	private void showPaused(Recording.View recording)
	{
		paused = recording.isPaused();
		String text = !paused && recording.isFull() ? "The list is full. What you do now is not added." : paused ? CHOOSING : PLAYING;
		if (!text.equals(explanation.getText()))
		{
			explanation.setText(text);
			explanation.setForeground(recording.isFull() && !paused ? SplitsPainter.BEHIND : Stone.DIMMED);
			pause.setText(paused ? "Record more" : "Stop recording");
			nameRow.setVisible(paused);
			choices.setVisible(paused);
			revalidate();
		}
	}

	/** Shows what each kept event does in the new route. The end is only known once the recording has stopped. */
	private void markEvents()
	{
		int count = getKept().size();
		int kept = 0;
		for (Row row : rows)
		{
			if (!row.box.isSelected())
			{
				row.setMark("", null);
				continue;
			}
			boolean last = paused && kept > 0 && kept == count - 1;
			row.setMark(kept == 0 || last ? "" : String.valueOf(kept), kept == 0 ? Icons.START : last ? Icons.FINISH : null);
			kept++;
		}
	}

	/**
	 * Shows a field for the name of each split, once the player chooses the events. The first event ends none.
	 */
	private void nameSplits()
	{
		List<GameEvent> kept = paused ? getKept() : List.of();
		if (kept.equals(named))
		{
			return;
		}
		named = kept;
		Route route = kept.size() < 2 ? null : Route.custom("", "", kept);
		List<String> usual = route == null ? List.of() : SplitNames.of(route.getStartEvent(), route.getSteps());
		int split = -1;
		for (Row row : rows)
		{
			boolean ends = paused && row.box.isSelected() && split >= 0 && split < usual.size();
			row.splitNameRow.setVisible(ends);
			if (ends)
			{
				row.splitName.setUsual(usual.get(split));
			}
			split += row.box.isSelected() ? 1 : 0;
		}
		revalidate();
		repaint();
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
		List<GameEvent> kept = getKept();
		if (kept.size() > 1 && kept.get(kept.size() - 1).getCategory() == GameEvent.Category.LAP)
		{
			// The lap is complete, and the player may still be running.
			return false;
		}
		// Most runs need one start only, nobody can plan on what drops, and most attacks are on the way to something else.
		return kept.isEmpty()
			|| !event.isAttack() && event.getCategory() != GameEvent.Category.START && event.getCategory() != GameEvent.Category.COLLECTION_LOG
			&& !event.getName().startsWith("Take ") && !event.getName().startsWith(ChatEvents.CHALLENGE_COMPLETE);
	}

	List<GameEvent> getKept()
	{
		return rows.stream().filter(row -> row.box.isSelected()).map(row -> row.line.getEvent()).collect(Collectors.toList());
	}
}
