package com.osrsspeedrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.Set;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.runelite.client.ui.FontManager;

/**
 * Draws the timer and its splits as they are shown over the game.
 */
@UtilityClass
class SplitsPainter
{
	static final Color AHEAD = new Color(0x3DDC6B);
	static final Color BEHIND = new Color(0xFF5A4F);
	static final Color GOLD = new Color(0xFFD23F);
	static final Color AVERAGE = new Color(0x9CC9FF);

	static final Color BACKGROUND = new Color(18, 18, 22, 215);
	private static final Color CURRENT_ROW = new Color(46, 88, 160, 190);
	static final Color SEPARATOR = new Color(255, 255, 255, 35);
	static final Color DIMMED = new Color(0xA8A8B0);

	static final int WARNING_HEIGHT = 20;
	private static final int PADDING = 8;
	private static final int HEADER_HEIGHT = 24;
	private static final int ROW_HEIGHT = 21;
	private static final int GROUP_HEIGHT = 34;
	private static final int FOOTER_HEIGHT = 44;
	private static final int TIME_WIDTH = 54;
	private static final int COUNT_WIDTH = 44;
	private static final int INDENT = 10;

	/**
	 * Writes a warning under the timer.
	 */
	static void paintWarning(Graphics2D graphics, String text, int y, int width)
	{
		graphics.setColor(BACKGROUND);
		graphics.fillRect(0, y, width, WARNING_HEIGHT);
		graphics.setFont(FontManager.getRunescapeSmallFont());
		drawLeft(graphics, fit(graphics, text, width - 2 * PADDING), PADDING, y + 14, BEHIND);
	}

	static int height(SplitsView view, Set<Section> sections)
	{
		return sections.stream().mapToInt(section -> height(view, sections, section)).sum();
	}

	private static int height(SplitsView view, Set<Section> sections, Section section)
	{
		switch (section)
		{
			case TITLE:
				return HEADER_HEIGHT;
			case SPLITS:
				return view.getGroups().isEmpty() ? view.getRows().size() * ROW_HEIGHT
					: SplitGroup.aroundCurrent(view.getGroups(), view.getPhase()).stream().mapToInt(SplitsPainter::height).sum();
			case TIMER:
				return FOOTER_HEIGHT;
			case PERSONAL_BEST:
				return sections.contains(Section.TIMER) ? 0 : ROW_HEIGHT;
			case GRAPH:
				return (view.getLook().getGraphs() == GraphType.CURVE ? 0 : GraphPainter.HEIGHT)
					+ (view.getLook().getGraphs() == GraphType.GAP ? 0 : CurvePainter.HEIGHT);
			default:
				return ROW_HEIGHT;
		}
	}

	private static int height(SplitGroup group)
	{
		if (group.isRoom())
		{
			return ROW_HEIGHT * (group.isCurrent() ? 1 + group.getTo() - group.getFrom() : 1);
		}
		return group.isSingle() ? ROW_HEIGHT : GROUP_HEIGHT;
	}

	static void paint(Graphics2D graphics, SplitsView view, int width, Set<Section> sections)
	{
		Graphics2D copy = (Graphics2D) graphics.create();
		for (Section section : Section.values())
		{
			int height = sections.contains(section) ? height(view, sections, section) : 0;
			if (height > 0)
			{
				copy.setStroke(new BasicStroke(1));
				if (section != Section.GRAPH)
				{
					copy.setColor(BACKGROUND);
					copy.fillRect(0, 0, width, height);
				}
				paint(copy, view, width, section, sections);
				copy.translate(0, height);
			}
		}
		copy.dispose();
	}

	private static void paint(Graphics2D graphics, SplitsView view, int width, Section section, Set<Section> sections)
	{
		TimeFormat format = view.getFormat();
		switch (section)
		{
			case TITLE:
				graphics.setFont(FontManager.getRunescapeBoldFont());
				drawCentered(graphics, fit(graphics, view.getRoute().getName(), width - 2 * PADDING), width, HEADER_HEIGHT);
				break;
			case SPLITS:
				graphics.setFont(FontManager.getRunescapeFont());
				int y = 0;
				if (view.getGroups().isEmpty())
				{
					for (SplitRow row : view.getRows())
					{
						drawRow(graphics, row, 0, y, width);
						y += ROW_HEIGHT;
					}
				}
				for (SplitGroup group : SplitGroup.aroundCurrent(view.getGroups(), view.getPhase()))
				{
					if (group.isRoom())
					{
						drawRoom(graphics, view, group, y, width);
					}
					else
					{
						drawGroup(graphics, group, y, width);
					}
					y += height(group);
				}
				break;
			case TIMER:
				graphics.setColor(SEPARATOR);
				graphics.drawLine(0, 0, width - 1, 0);
				graphics.setFont(FontManager.getRunescapeBoldFont().deriveFont(32f));
				drawTimeRight(graphics, format.elapsed(view), width - PADDING, 33, view.getTimerColor());
				if (sections.contains(Section.PERSONAL_BEST))
				{
					graphics.setFont(FontManager.getRunescapeSmallFont());
					drawLeft(graphics, "PB", PADDING, 19, DIMMED);
					drawLeft(graphics, view.getPersonalBest(), PADDING, 33, Color.WHITE);
				}
				break;
			case PERSONAL_BEST:
				drawDetail(graphics, "Personal best", view.getPersonalBest(), Color.WHITE, width);
				break;
			case CURRENT_SPLIT:
				drawCurrentSplit(graphics, view, width);
				break;
			case GRAPH:
				Graphics2D graph = (Graphics2D) graphics.create();
				if (view.getLook().getGraphs() != GraphType.CURVE)
				{
					GraphPainter.paint((Graphics2D) graph.create(), view, width);
					graph.translate(0, GraphPainter.HEIGHT);
				}
				if (view.getLook().getGraphs() != GraphType.GAP)
				{
					CurvePainter.paint(graph, view, width);
				}
				graph.dispose();
				break;
			case PREVIOUS_SEGMENT:
				Integer previous = view.getPreviousSegment();
				drawDetail(graphics, "Previous segment", previous == null ? "-" : format.delta(previous),
					previous == null ? DIMMED : previous <= 0 ? AHEAD : BEHIND, width);
				break;
			case BEST_POSSIBLE_TIME:
				drawTime(graphics, "Best possible time", view.getBestPossibleTime(), format, width);
				break;
			case SUM_OF_BEST:
				drawTime(graphics, "Sum of best", view.getSumOfBest(), format, width);
				break;
		}
	}

	private static void drawCurrentSplit(Graphics2D graphics, SplitsView view, int width)
	{
		SplitRow current = view.getRows().stream().filter(SplitRow::isCurrent).findFirst().orElse(null);
		if (current == null)
		{
			drawDetail(graphics, "Current split", "-", DIMMED, width);
			return;
		}

		Integer comparison = view.getComparisonSegment();
		String target = comparison == null ? "" : " / " + view.getFormat().ticks(comparison);
		boolean late = comparison != null && view.getTicks() - view.getSplitStart() > comparison;
		graphics.setFont(FontManager.getRunescapeFont());
		int targetWidth = timeWidth(graphics, target);
		String time = view.getFormat().elapsedSplit(view);
		int nameWidth = width - 3 * PADDING - targetWidth - timeWidth(graphics, time);
		drawDetail(graphics, fit(graphics, current.getName(), nameWidth), target, DIMMED, width);
		drawTimeRight(graphics, time, width - PADDING - targetWidth, 16, late ? BEHIND : Color.WHITE);
	}

	private static void drawTime(Graphics2D graphics, String name, @Nullable Integer ticks, TimeFormat format, int width)
	{
		drawDetail(graphics, name, ticks == null ? "-" : format.ticks(ticks), ticks == null ? DIMMED : Color.WHITE, width);
	}

	private static void drawDetail(Graphics2D graphics, String name, String value, Color color, int width)
	{
		graphics.setFont(FontManager.getRunescapeFont());
		graphics.setColor(SEPARATOR);
		graphics.drawLine(0, 0, width - 1, 0);
		drawLeft(graphics, name, PADDING, 16, DIMMED);
		drawTimeRight(graphics, value, width - PADDING, 16, color);
	}

	/** Draws a room like a split, with its own splits under it while the player is there. */
	private static void drawRoom(Graphics2D graphics, SplitsView view, SplitGroup group, int y, int width)
	{
		drawRow(graphics, group.getName(), group.getDelta(), group.getDeltaColor(), group.getTime(), group.isDone(), false, 0, y, width);
		for (int i = group.getFrom(); group.isCurrent() && i < group.getTo(); i++)
		{
			drawRow(graphics, view.getRows().get(i), INDENT, y + (1 + i - group.getFrom()) * ROW_HEIGHT, width);
		}
	}

	/** Draws a group like a split, with how much of it is done under its name. */
	private static void drawGroup(Graphics2D graphics, SplitGroup group, int y, int width)
	{
		if (!group.isSingle() && group.isCurrent())
		{
			graphics.setColor(CURRENT_ROW);
			graphics.fillRect(0, y + ROW_HEIGHT, width, GROUP_HEIGHT - ROW_HEIGHT);
		}
		drawRow(graphics, group.getName(), group.getDelta(), group.getDeltaColor(), group.getTime(), group.isDone(), group.isCurrent(), 0, y, width);
		if (group.isSingle())
		{
			return;
		}
		graphics.setFont(FontManager.getRunescapeSmallFont());
		drawLeft(graphics, group.getCount() + "/" + group.getSize(), PADDING, y + 29, DIMMED);
		graphics.setFont(FontManager.getRunescapeFont());
		int left = PADDING + COUNT_WIDTH;
		int barWidth = width - PADDING - left;
		graphics.setColor(SEPARATOR);
		graphics.fillRect(left, y + 23, barWidth, 4);
		graphics.setColor(group.isDone() ? DIMMED : AVERAGE);
		graphics.fillRect(left, y + 23, barWidth * group.getCount() / group.getSize(), 4);
	}

	private static void drawRow(Graphics2D graphics, SplitRow row, int indent, int y, int width)
	{
		drawRow(graphics, row.getName(), row.getDelta(), row.getDeltaColor(), row.getTime(), row.isDone(), row.isCurrent(), indent, y, width);
	}

	private static void drawRow(Graphics2D graphics, String name, String delta, Color deltaColor, String time, boolean done, boolean current,
		int indent, int y, int width)
	{
		if (current)
		{
			graphics.setColor(CURRENT_ROW);
			graphics.fillRect(0, y, width, ROW_HEIGHT);
		}
		graphics.setColor(SEPARATOR);
		graphics.drawLine(0, y, width - 1, y);

		int baseline = y + 16;
		int nameWidth = width - 3 * PADDING - indent - TIME_WIDTH - timeWidth(graphics, delta);
		drawLeft(graphics, fit(graphics, name, nameWidth), PADDING + indent, baseline, Color.WHITE);
		drawTimeRight(graphics, delta, width - PADDING - TIME_WIDTH, baseline, deltaColor);
		drawTimeRight(graphics, time, width - PADDING, baseline, done ? Color.WHITE : DIMMED);
	}

	/**
	 * Shortens a text that is too wide.
	 */
	static String fit(Graphics2D graphics, String text, int width)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		if (metrics.stringWidth(text) <= width)
		{
			return text;
		}
		int length = text.length();
		while (length > 0 && metrics.stringWidth(text.substring(0, length) + "...") > width)
		{
			length--;
		}
		return text.substring(0, length).trim() + "...";
	}

	static void drawCentered(Graphics2D graphics, String text, int width, int height)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		int x = (width - metrics.stringWidth(text)) / 2;
		drawLeft(graphics, text, x, (height + metrics.getAscent()) / 2, Color.WHITE);
	}

	static void drawRight(Graphics2D graphics, String text, int right, int baseline, Color color)
	{
		drawLeft(graphics, text, right - graphics.getFontMetrics().stringWidth(text), baseline, color);
	}

	static void drawTimeRight(Graphics2D graphics, String text, int right, int baseline, Color color)
	{
		drawTimeLeft(graphics, text, right - timeWidth(graphics, text), baseline, color);
	}

	static void drawTimeLeft(Graphics2D graphics, String text, int x, int baseline, Color color)
	{
		drawTime(graphics, text, x + 1, baseline + 1, Color.BLACK);
		drawTime(graphics, text, x, baseline, color);
	}

	/**
	 * Writes a text in which all digits are equally wide, so that a running time does not move, nor what is around it.
	 */
	static void drawTime(Graphics2D graphics, String text, int x, int baseline, Color color)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		int digitWidth = digitWidth(metrics);
		graphics.setColor(color);
		int left = x;
		for (int i = 0; i < text.length(); i++)
		{
			char letter = text.charAt(i);
			int width = metrics.charWidth(letter);
			int space = isDigit(letter) ? digitWidth - width : 0;
			graphics.drawString(String.valueOf(letter), left + space / 2, baseline);
			left += width + space;
		}
	}

	static int timeWidth(Graphics2D graphics, String text)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		int digitWidth = digitWidth(metrics);
		return text.chars().map(letter -> isDigit((char) letter) ? digitWidth : metrics.charWidth(letter)).sum();
	}

	private static int digitWidth(FontMetrics metrics)
	{
		return IntStream.rangeClosed('0', '9').map(metrics::charWidth).max().orElse(0);
	}

	private static boolean isDigit(char letter)
	{
		return letter >= '0' && letter <= '9';
	}

	static void drawLeft(Graphics2D graphics, String text, int x, int baseline, Color color)
	{
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 1, baseline + 1);
		graphics.setColor(color);
		graphics.drawString(text, x, baseline);
	}
}
