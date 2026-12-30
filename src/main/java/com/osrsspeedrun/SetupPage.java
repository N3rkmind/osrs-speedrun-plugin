package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.FontManager;

/**
 * Asks for the main settings one by one, the first time the plugin is opened. Each answer applies at once, and the timer
 * below shows what it does: that of the run being timed, or of an {@link ExampleRun}. Who to race against is
 * easier to see in a {@link RacePicture}.
 */
class SetupPage extends JPanel
{
	private static final int GAP = 6;
	private static final int FRAME_MILLIS = 40;
	/** The celebration starts over after this long. */
	private static final long CELEBRATION_NANOS = 6_000_000_000L;

	private final SpeedrunPanel.Controller controller;
	private final Runnable onDone;
	private final List<Question> questions;
	private final JButton back = Icons.button(Icons.BACK, "Back to the last question", () -> ask(this.position - 1));
	private final JLabel progress = createLabel(FontManager.getRunescapeSmallFont(), Stone.DIMMED);
	private final JLabel text = createLabel(FontManager.getRunescapeBoldFont(), Stone.ORANGE);
	private final JPanel answers = new JPanel();
	/** Moved to the right, so that it is seen to belong to the answer above it. */
	private final LookParts parts;
	private final JButton next = Stone.button("", this::goOn);
	private final JLabel previewTitle = createLabel(FontManager.getRunescapeSmallFont(), Stone.DIMMED);
	private final OverlayPreview preview = new OverlayPreview();
	private final RacePicture race = new RacePicture();
	/** Only runs while this page is open. */
	private final Timer animation = new Timer(FRAME_MILLIS, e -> showPreview());

	private SplitsView shown = SplitsView.EMPTY;
	private int position;
	/** When the example began. */
	private long exampleStart = System.nanoTime();
	private FinishEffect playing;

	/**
	 * @param onDone called after the last question, or when the player wants no more of them
	 */
	SetupPage(SpeedrunPanel.Controller controller, Runnable onDone)
	{
		super(new BorderLayout(0, 10));
		this.controller = controller;
		this.onDone = onDone;
		questions = Question.createAll(controller);
		parts = new LookParts(controller::setLook);
		parts.setBorder(new EmptyBorder(0, 18, GAP, 0));
		parts.setAlignmentX(LEFT_ALIGNMENT);
		parts.setMaximumSize(new Dimension(Integer.MAX_VALUE, parts.getPreferredSize().height));
		setOpaque(false);

		JPanel header = new JPanel(new BorderLayout(8, 8));
		header.setOpaque(false);
		header.add(back, BorderLayout.WEST);
		header.add(progress, BorderLayout.CENTER);
		header.add(text, BorderLayout.SOUTH);
		add(header, BorderLayout.NORTH);

		answers.setLayout(new BoxLayout(answers, BoxLayout.Y_AXIS));
		answers.setOpaque(false);
		add(answers, BorderLayout.CENTER);

		JButton skip = Stone.button("Skip the wizard", onDone);
		skip.setToolTipText("Keeps the other settings as they are");
		JPanel buttons = new JPanel(new BorderLayout(0, GAP));
		buttons.setOpaque(false);
		buttons.add(next, BorderLayout.NORTH);
		buttons.add(skip, BorderLayout.SOUTH);
		JPanel example = new JPanel(new BorderLayout(0, 4));
		example.setOpaque(false);
		example.add(previewTitle, BorderLayout.NORTH);
		example.add(preview, BorderLayout.CENTER);
		example.add(race, BorderLayout.SOUTH);
		JPanel footer = new JPanel(new BorderLayout(0, 12));
		footer.setOpaque(false);
		footer.add(buttons, BorderLayout.NORTH);
		footer.add(example, BorderLayout.CENTER);
		add(footer, BorderLayout.SOUTH);
		start();
	}

	private static JLabel createLabel(Font font, Color color)
	{
		JLabel label = new JLabel();
		label.setFont(font);
		label.setForeground(color);
		return label;
	}

	/** Goes back to the first question. */
	void start()
	{
		ask(0);
	}

	private void goOn()
	{
		if (position + 1 == questions.size())
		{
			onDone.run();
		}
		else
		{
			ask(position + 1);
		}
	}

	private void ask(int position)
	{
		this.position = position;
		exampleStart = System.nanoTime();
		Question question = questions.get(position);
		back.setVisible(position > 0);
		race.setVisible(question.isRace());
		preview.setVisible(!question.isRace());
		previewTitle.setVisible(!question.isRace());
		progress.setText("Question " + (position + 1) + " of " + questions.size());
		text.setText(question.getText());
		next.setText(position + 1 == questions.size() ? "Done" : "Next");
		answers.removeAll();
		for (Question.Answer answer : question.getAnswers())
		{
			Card card = new Card(answer);
			answers.add(card);
			answers.add(Box.createVerticalStrut(GAP));
			if (answer.isParts())
			{
				answers.add(parts);
			}
		}
		show(shown);
		revalidate();
		repaint();
	}

	void show(SplitsView view)
	{
		shown = view;
		showPreview();
		for (Component part : answers.getComponents())
		{
			if (part instanceof Card)
			{
				((Card) part).update(view);
			}
		}
		parts.show(view.getLook());
		parts.setVisible(questions.get(position).getAnswers().stream().anyMatch(answer -> answer.isParts() && answer.getChosen().test(view)));
	}

	private void showPreview()
	{
		long now = System.nanoTime();
		if (questions.get(position).isRace())
		{
			race.show(shown.getPluginOptions(), now - exampleStart);
			return;
		}
		Outcome outcome = questions.get(position).getOutcome();
		boolean example = outcome != null || shown.getPhase() != Run.Phase.RUNNING;
		if (outcome != null)
		{
			FinishEffect effect = controller.getFinishEffect(outcome);
			if (effect != playing || now - exampleStart > CELEBRATION_NANOS)
			{
				playing = effect;
				exampleStart = now;
			}
			preview.show(ExampleRun.finished(outcome, shown), ExampleRun.finish(outcome, exampleStart, shown), effect);
		}
		else
		{
			preview.show(example ? ExampleRun.running(now - exampleStart, shown) : shown);
		}
		previewTitle.setText(example ? "An example" : "Your timer");
	}

	@Override
	public void addNotify()
	{
		super.addNotify();
		animation.start();
	}

	@Override
	public void removeNotify()
	{
		animation.stop();
		super.removeNotify();
	}

	private static class Card extends JComponent
	{
		private final Question.Answer answer;
		private boolean chosen;
		private boolean hovered;

		private Card(Question.Answer answer)
		{
			this.answer = answer;
			setAlignmentX(LEFT_ALIGNMENT);
			setPreferredSize(new Dimension(0, 42));
			setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
			setToolTipText(answer.getName());
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					if (!chosen)
					{
						answer.getChoose().run();
					}
				}

				@Override
				public void mouseEntered(MouseEvent e)
				{
					hovered = true;
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e)
				{
					hovered = false;
					repaint();
				}
			});
		}

		private void update(SplitsView view)
		{
			boolean now = answer.getChosen().test(view);
			if (now != chosen)
			{
				chosen = now;
				repaint();
			}
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D graphics = (Graphics2D) g.create();
			int width = getWidth();
			int height = getHeight();
			Stone.paintHero(graphics, 0, 0, width, height);
			graphics.setFont(FontManager.getRunescapeFont());
			SplitsPainter.drawLeft(graphics, answer.getName(), 10, 18, chosen ? Stone.ORANGE : Color.WHITE);
			graphics.setFont(FontManager.getRunescapeSmallFont());
			SplitsPainter.drawLeft(graphics, answer.getDescription(), 10, 34, Stone.DIMMED);
			if (chosen)
			{
				graphics.setColor(Stone.ORANGE);
				graphics.drawRect(0, 0, width - 1, height - 1);
				graphics.drawRect(1, 1, width - 3, height - 3);
			}
			if (hovered)
			{
				graphics.setColor(new Color(255, 255, 255, 18));
				graphics.fillRect(0, 0, width, height);
			}
			graphics.dispose();
		}
	}
}
