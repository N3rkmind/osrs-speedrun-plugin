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
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import lombok.Getter;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.ImageUtil;

/**
 * Makes a new route: it lists what happens while the player does the run once. Then the player stops the recording and keeps
 * the events they want. A route made before is edited the same way, without doing the run again.
 */
class RecordingPanel extends JPanel
{
	private static final String PLAYING = "Do your run once, then stop the recording to choose its events. For a course, begin at its first obstacle and do one lap.";
	private static final String CHOOSING = "Tick the events to keep. The first starts the timer, the flag marks the one that ends it. "
		+ "Each one after the first ends a split. The pencil names an event, or adds other ways to start.";
	private static final int TEXT_WIDTH = PluginPanel.PANEL_WIDTH - 2 * PluginPanel.BORDER_OFFSET;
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
	private final OptionTiles options = new OptionTiles(this::choose, this::chooseLook);
	private RouteOptions chosen = RouteOptions.DEFAULT;
	private RouteOptions pluginOptions = SplitsView.EMPTY.getPluginOptions();
	private final JButton save = Stone.button("Save", this::save);
	/** Says what is still needed before the route can be saved. */
	private final JTextArea missing = createText("", SplitsPainter.GOLD);
	/** Stays in view below the page. */
	@Getter
	private final JPanel footer = new JPanel(new BorderLayout(0, 8));

	private final SpeedrunPanel.Controller controller;
	private final BiConsumer<RecordedEvent, Consumer<BufferedImage>> icons;
	private final List<Row> rows = new ArrayList<>();
	private boolean paused;
	/** The row whose pencil was clicked, or null. */
	@Nullable
	private Row opened;
	/** The events the usual names of the splits were last made for. */
	private List<GameEvent> named = List.of();
	/** The events and other starts of the speedrun being edited, or null for a new one. */
	@Nullable
	private List<List<String>> before;
	/** What can start the timer instead of the first event. It is shown under that one. */
	private final List<String> otherStarts = new ArrayList<>();
	private final JPanel startChoices = new JPanel(new BorderLayout(0, 2));
	private final JPanel startRows = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
	private final JButton addStart = Stone.button("+ Another start", this::openStartMenu);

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
		private final JButton edit;
		private RecordedEvent line;

		private Row(RecordedEvent line, boolean kept, Consumer<Row> onEdit)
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
			edit = Icons.button(Icons.EDIT, "", () -> onEdit.accept(this));
			edit.setPreferredSize(new Dimension(24, 22));
			edit.setVisible(false);
			JPanel right = new JPanel(new BorderLayout(4, 0));
			right.setOpaque(false);
			right.add(mark, BorderLayout.CENTER);
			right.add(edit, BorderLayout.EAST);
			add(right, BorderLayout.EAST);
			splitName.addActionListener(e -> onEdit.accept(this));
			splitName.setText(line.getSplitName() == null ? "" : line.getSplitName());
			splitName.setToolTipText("What to call this. Leave it empty for the usual name.");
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
			showText("");
		}

		/**
		 * Shows the name of the split instead of its event once it has one, unless that name is being changed.
		 *
		 * @param more what to add to it
		 */
		private void showText(String more)
		{
			GameEvent event = line.getEvent();
			// The full name of a lap does not fit, and is in the tooltip.
			String text = event.getCategory() == GameEvent.Category.LAP ? "End of lap" : event.getShortName();
			String own = splitName.getText().trim();
			boolean named = edit != null && edit.isVisible() && !splitNameRow.isVisible() && !own.isEmpty();
			label.setText(named ? own : (line.getTimes() > 1 ? text + " x" + line.getTimes() : text) + more);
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
		header.add(title, BorderLayout.NORTH);
		add(header, BorderLayout.NORTH);

		startChoices.setOpaque(false);
		startRows.setOpaque(false);
		startChoices.add(startRows, BorderLayout.NORTH);
		// Not in the grid, which gives a button without a width of its own none.
		startChoices.add(addStart, BorderLayout.CENTER);
		startChoices.setBorder(new EmptyBorder(0, NAME_INDENT, 6, 0));
		addStart.setPreferredSize(new Dimension(0, 24));
		addStart.setToolTipText("What else can start the timer, when a run does not always begin the same way.");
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
		nameRow.add(nameLabel, BorderLayout.WEST);
		nameRow.add(name, BorderLayout.CENTER);

		choices.setOpaque(false);
		choices.setVisible(false);
		JLabel heading = new JLabel("Speedrun settings");
		heading.setFont(FontManager.getRunescapeBoldFont());
		heading.setForeground(Stone.ORANGE);
		heading.setToolTipText("What this speedrun is shown with, whatever the plugin settings say.");
		JPanel details = new JPanel(new BorderLayout(0, 8));
		details.setOpaque(false);
		details.add(nameRow, BorderLayout.NORTH);
		details.add(heading, BorderLayout.CENTER);
		details.add(options, BorderLayout.SOUTH);
		choices.add(details, BorderLayout.NORTH);
		missing.setVisible(false);
		save.setVisible(false);
		footer.setBackground(Stone.BACKGROUND);
		footer.add(explanation, BorderLayout.NORTH);
		footer.add(missing, BorderLayout.CENTER);
		footer.add(save, BorderLayout.SOUTH);
		JPanel bottom = new JPanel(new BorderLayout(0, 8));
		bottom.setOpaque(false);
		bottom.add(pause, BorderLayout.NORTH);
		bottom.add(choices, BorderLayout.CENTER);
		add(bottom, BorderLayout.SOUTH);
	}

	private static JTextArea createText(String text, Color color)
	{
		JTextArea area = new JTextArea(text)
		{
			@Override
			public Dimension getPreferredSize()
			{
				if (getWidth() <= 0)
				{
					// The number of lines depends on the width, which the first layout does not know yet. Borders make it negative.
					setSize(TEXT_WIDTH, Short.MAX_VALUE);
				}
				return super.getPreferredSize();
			}
		};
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
		controller.save(name.getText().trim(), getLines(), List.copyOf(otherStarts), chosen);
	}

	private void openStartMenu()
	{
		createStartMenu(getKept().get(0)).show(addStart, 0, addStart.getHeight());
	}

	private JPopupMenu createStartMenu(GameEvent first)
	{
		JPopupMenu menu = new JPopupMenu();
		if (first.getAnyKey() != null)
		{
			menu.add(createStartItem(first.getAnyKey()));
		}
		addStarts(menu, "Events of this run", rows.stream().map(row -> row.line.getEvent().getKey()).collect(Collectors.toList()), first);
		addStarts(menu, "Used lately", RouteDetails.keys(controller.getUsedEvents()), first);
		addStarts(menu, "Seen before", RouteDetails.keys(controller.getSeenEvents()), first);
		return menu;
	}

	private void addStarts(JPopupMenu menu, String title, List<String> keys, GameEvent first)
	{
		JMenu submenu = new JMenu(title);
		keys.stream()
			.distinct()
			.filter(key -> !key.equals(first.getKey()) && !otherStarts.contains(key))
			.forEach(key -> submenu.add(createStartItem(key)));
		if (submenu.getItemCount() > 0)
		{
			menu.add(submenu);
		}
	}

	private JMenuItem createStartItem(String key)
	{
		JMenuItem item = new JMenuItem(GameEvent.describeStart(key));
		item.addActionListener(e -> addStart(key));
		return item;
	}

	void addStart(String key)
	{
		if (!otherStarts.contains(key))
		{
			otherStarts.add(key);
			showStarts();
		}
	}

	private void showStarts()
	{
		showRows();
		startRows.removeAll();
		for (String key : otherStarts)
		{
			JPanel row = new JPanel(new BorderLayout(4, 0));
			row.setOpaque(false);
			JLabel label = new JLabel("or " + GameEvent.describeStart(key));
			label.setFont(FontManager.getRunescapeFont());
			label.setForeground(Color.WHITE);
			label.setToolTipText(label.getText().substring("or ".length()));
			JButton remove = Stone.redButton("x", () ->
			{
				otherStarts.remove(key);
				showStarts();
			});
			remove.setPreferredSize(new Dimension(22, 20));
			remove.setToolTipText("This no longer starts the timer.");
			row.add(label, BorderLayout.CENTER);
			row.add(remove, BorderLayout.EAST);
			startRows.add(row);
		}
		revalidate();
		repaint();
	}

	/**
	 * @return all events with what the player chose for them
	 */
	List<RecordedEvent> getLines()
	{
		return rows.stream().map(Row::getChosen).collect(Collectors.toList());
	}

	private void choose(RouteOptions chosen)
	{
		this.chosen = chosen;
		showOptions();
	}

	private void chooseLook(Look look)
	{
		choose(chosen.withLook(look));
	}

	private void showOptions()
	{
		options.show(chosen, pluginOptions);
		options.showLook(chosen.orElse(pluginOptions), name.getText().trim(), getSplitNames());
	}

	private List<String> getSplitNames()
	{
		List<Row> kept = rows.stream().filter(row -> row.box.isSelected()).collect(Collectors.toList());
		if (kept.size() < 2)
		{
			return List.of();
		}
		Route route = Route.custom("", "", getKept());
		List<String> names = new ArrayList<>(SplitNames.of(route.getStartEvent(), route.getSteps()));
		for (int i = 0; i < names.size(); i++)
		{
			String own = kept.get(i + 1).splitName.getText().trim();
			names.set(i, own.isEmpty() ? names.get(i) : own);
		}
		return names;
	}

	/**
	 * Sets what the speedrun is shown with where nothing is chosen for it.
	 *
	 * @param finished how many runs it has, or null if it is a new one
	 */
	void setPluginOptions(RouteOptions pluginOptions, @Nullable Integer finished)
	{
		options.setFinished(finished);
		this.pluginOptions = pluginOptions;
		showOptions();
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
		int answer = JOptionPane.showConfirmDialog(this, "Remove all events of this recording (" + rows.size() + ") and begin again?",
			"Reset recording", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		if (answer == JOptionPane.YES_OPTION)
		{
			controller.setRecording(true);
		}
	}

	private JPopupMenu createMenu()
	{
		JPopupMenu menu = new JPopupMenu();
		menu.add(createSubmenu("Moons of Peril", KnownEvents.getMoonEvents()));
		menu.add(createSubmenu("Herbiboar", HerbiboarTrail.EVENTS));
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
		options.close();
		title.setTitle("New speedrun");
		name.setText("");
		choose(RouteOptions.DEFAULT);
		before = null;
		otherStarts.clear();
		showStarts();
		rows.clear();
		opened = null;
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
		choose(chosen);
		otherStarts.clear();
		if (route.hasOtherStarts())
		{
			otherStarts.addAll(route.getOtherStarts());
		}
		showStarts();
		before = List.of(RouteDetails.keys(route.getEvents()), List.copyOf(otherStarts));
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
			if (!row.line.equals(lines.get(same)))
			{
				row.setLine(lines.get(same));
				icons.accept(row.line, row::setIcon);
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
			Row row = new Row(line, line.getKept() == null ? isUsuallyKept(event) : line.isKept(), this::open);
			icons.accept(line, row::setIcon);
			rows.add(row);
			suggestName(event);
			list.add(row);
			revalidate();
			if (before == null)
			{
				// Once it has its place, so that the newest event and the button to stop are in view.
				SwingUtilities.invokeLater(() -> pause.scrollRectToVisible(new Rectangle(pause.getSize())));
			}
		}
		showPaused(recording);
		markEvents();
		nameSplits();
		showOptions();

		String text = describeMissing(getKept().size(), name.getText().trim());
		save.setEnabled(text.isEmpty());
		if (text.isEmpty() && recording.isVersioned() && !List.of(RouteDetails.keys(getKept()), otherStarts).equals(before))
		{
			text = "This speedrun has times, so it stays as it is. Saving makes a new version with its own times.";
		}
		if (!text.equals(missing.getText()))
		{
			missing.setText(text);
			missing.setVisible(!text.isEmpty() && paused);
			footer.revalidate();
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
		title.setTitle(recording.getEdited() != null ? "Edit speedrun" : paused ? "New speedrun" : "Record speedrun");
		String text = !paused && recording.isFull() ? "The list is full. What you do now is not added." : paused ? CHOOSING : PLAYING;
		if (!text.equals(explanation.getText()))
		{
			explanation.setText(text);
			explanation.setForeground(recording.isFull() && !paused ? SplitsPainter.BEHIND : Stone.DIMMED);
			pause.setText(paused ? "Record more" : "Stop recording");
			choices.setVisible(paused);
			save.setVisible(paused);
			missing.setVisible(paused && !missing.getText().isEmpty());
			footer.revalidate();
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
	 * Opens what can be changed about an event, or closes it if it is open.
	 */
	private void open(Row row)
	{
		opened = row == opened ? null : row;
		showRows();
		if (opened != null)
		{
			opened.splitName.requestFocusInWindow();
		}
	}

	void open(int row)
	{
		open(rows.get(row));
	}

	private void nameSplits()
	{
		List<GameEvent> kept = paused ? getKept() : List.of();
		if (!kept.equals(named))
		{
			named = kept;
			showRows();
		}
	}

	/**
	 * Gives each kept event a pencil, once the player chooses the events. It opens a name, and at the first one the other
	 * starts too.
	 */
	private void showRows()
	{
		List<GameEvent> kept = named;
		if (opened != null && (!paused || !opened.box.isSelected()))
		{
			opened = null;
		}
		Route route = kept.size() < 2 ? null : Route.custom("", "", kept);
		List<String> usual = route == null ? List.of() : SplitNames.of(route.getStartEvent(), route.getSteps());
		int split = -1;
		list.remove(startChoices);
		for (Row row : rows)
		{
			boolean first = paused && split < 0 && row.box.isSelected();
			boolean ends = paused && row.box.isSelected() && split >= 0 && split < usual.size();
			if (first && row == opened)
			{
				list.add(startChoices, List.of(list.getComponents()).indexOf(row) + 1);
			}
			row.edit.setVisible(first || ends);
			row.edit.setToolTipText(first ? "Name the start, or choose what else can start the timer" : "Name this split");
			row.splitNameRow.setVisible((first || ends) && row == opened);
			if (first || ends)
			{
				row.splitName.setUsual(first ? row.line.getEvent().getShortName() : usual.get(split));
			}
			row.showText(first && row != opened && !otherStarts.isEmpty() ? " +" + otherStarts.size() : "");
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
