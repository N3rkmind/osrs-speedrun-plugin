package com.osrsspeedrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.FontManager;

/**
 * The settings of the side panel: the wizard that goes through them with examples, then each of them on a line of its own.
 */
class SettingsPage extends JPanel
{
	private static final int GAP = 4;

	private final List<Line> lines = new ArrayList<>();

	SettingsPage(SpeedrunPanel.Controller controller, Runnable onBack, Runnable onWizard)
	{
		super(new BorderLayout(0, 12));
		setOpaque(false);
		JPanel top = new JPanel(new BorderLayout(0, 12));
		top.setOpaque(false);
		top.add(new PageHeader("Settings", onBack), BorderLayout.NORTH);
		top.add(new Wizard(onWizard), BorderLayout.CENTER);
		add(top, BorderLayout.NORTH);

		JPanel list = new JPanel(new GridBagLayout());
		list.setOpaque(false);
		for (Question question : Question.createAll(controller))
		{
			Line line = new Line(question, controller);
			lines.add(line);
			Stone.addLine(list, line, GAP);
		}
		add(list, BorderLayout.CENTER);
		add(Stone.button("RuneLite settings", controller::openSettings), BorderLayout.SOUTH);
	}

	void show(SplitsView view)
	{
		lines.forEach(line -> line.show(view));
	}

	/** Closes every line. */
	void close()
	{
		lines.forEach(line -> line.setOpen(false));
	}

	/** Without the look and the behavior of a usual button. */
	private abstract static class FlatButton extends JButton
	{
		private FlatButton(String name, int height, Runnable onClick)
		{
			setName(name);
			setPreferredSize(new Dimension(0, height));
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
			graphics.setFont(FontManager.getRunescapeSmallFont());
			paint(graphics, getModel().isRollover());
			graphics.dispose();
		}

		abstract void paint(Graphics2D graphics, boolean hovered);
	}

	private static class Wizard extends FlatButton
	{
		private static final int CIRCLE = 46;
		private static final int SYMBOL = 26;

		private Wizard(Runnable onClick)
		{
			super("Config wizard", 66, onClick);
			setToolTipText("Goes through all of the settings below, and shows what each one does");
		}

		@Override
		void paint(Graphics2D graphics, boolean hovered)
		{
			Stone.paintFlat(graphics, getWidth(), getHeight(), hovered);
			graphics.setColor(Stone.ORANGE);
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
			graphics.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 8, 8);
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
			Stone.paintCircle(graphics, 10, 10, CIRCLE);
			Icons.Symbol.WAND.paint(graphics, 10 + (CIRCLE - SYMBOL) / 2, 10 + (CIRCLE - SYMBOL) / 2, SYMBOL);
			SplitsPainter.drawLeft(graphics, "Step by step, with examples", 66, 48, Stone.DIMMED);
			graphics.setFont(FontManager.getRunescapeBoldFont());
			SplitsPainter.drawLeft(graphics, getName(), 66, 30, Stone.ORANGE);
		}
	}

	/** A setting and what it is now. A click opens what it can be. */
	private class Line extends JPanel
	{
		private final Question question;
		private final FlatButton head;
		private final JPanel body = new JPanel(new GridBagLayout())
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Stone.paintFlat((Graphics2D) g, getWidth(), getHeight(), false, false, true);
			}
		};
		private final List<Choice> choices = new ArrayList<>();
		private final LookParts parts;
		private String answer = "";

		private Line(Question question, SpeedrunPanel.Controller controller)
		{
			super(new BorderLayout());
			this.question = question;
			setOpaque(false);
			head = new FlatButton(question.getTitle(), 32, this::toggle)
			{
				@Override
				void paint(Graphics2D graphics, boolean hovered)
				{
					boolean open = body.isVisible();
					Stone.paintFlat(graphics, getWidth(), getHeight(), hovered, true, !open);
					Stone.paintArrow(graphics, getWidth() - 19, getHeight() / 2, open);
					SplitsPainter.drawLeft(graphics, getName(), 10, 21, Stone.DIMMED);
					SplitsPainter.drawRight(graphics, answer, getWidth() - 26, 21, open ? Stone.ORANGE : Color.WHITE);
				}
			};
			head.setToolTipText(question.getText());
			body.setOpaque(false);
			body.setBorder(new EmptyBorder(0, 0, 6, 0));
			body.setVisible(false);
			parts = new LookParts(controller::setLook);
			parts.setBorder(new EmptyBorder(2, 20, 0, 4));
			for (Question.Answer next : question.getAnswers())
			{
				Choice choice = new Choice(next);
				choices.add(choice);
				Stone.addLine(body, choice, 0);
			}
			Stone.addLine(body, parts, 0);
			add(head, BorderLayout.NORTH);
			add(body, BorderLayout.CENTER);
		}

		private void toggle()
		{
			boolean open = !body.isVisible();
			close();
			setOpen(open);
		}

		private void setOpen(boolean open)
		{
			body.setVisible(open);
			revalidate();
			repaint();
		}

		private void show(SplitsView view)
		{
			String now = question.getAnswer(view);
			if (!now.equals(answer))
			{
				answer = now;
				repaint();
			}
			choices.forEach(choice -> choice.show(view));
			parts.show(view.getLook());
			parts.setVisible(question.getAnswers().stream().anyMatch(next -> next.isParts() && next.getChosen().test(view)));
		}
	}

	private static class Choice extends FlatButton
	{
		private final Question.Answer answer;

		private Choice(Question.Answer answer)
		{
			super(answer.getName(), 22, answer.getChoose());
			this.answer = answer;
			setToolTipText(answer.getDescription());
		}

		private void show(SplitsView view)
		{
			boolean chosen = answer.getChosen().test(view);
			if (chosen != isSelected())
			{
				setSelected(chosen);
			}
		}

		@Override
		void paint(Graphics2D graphics, boolean hovered)
		{
			int left = 14;
			if (hovered)
			{
				graphics.setColor(Stone.CARD_LIGHT);
				graphics.fillRect(0, 0, getWidth(), getHeight());
			}
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setColor(isSelected() ? Stone.ORANGE : Stone.DIMMED);
			graphics.drawOval(left, 6, 9, 9);
			if (isSelected())
			{
				graphics.fillOval(left + 3, 9, 4, 4);
			}
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
			SplitsPainter.drawLeft(graphics, getName(), left + 17, 16, isSelected() ? Stone.ORANGE : Color.WHITE);
		}
	}
}
