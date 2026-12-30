package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.event.InputEvent;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import net.runelite.client.config.ConfigItem;
import org.junit.Test;

public class SpeedrunPanelTest
{
	@Test
	public void opensBeforeAnyRouteIsLoaded() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> new SpeedrunPanel(new IdleController()));
	}

	@Test
	public void neverNeedsATallerWindow() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RecordingPanel panel = new RecordingPanel(null, (line, onLoaded) ->
			{
			});
			// As in a window that has no size for it yet, where the borders leave less than nothing.
			panel.getFooter().setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
			panel.getFooter().setSize(0, 0);
			panel.getFooter().doLayout();
			assertTrue(panel.getFooter().getPreferredSize().height < 150);

			Container client = (Container) new SpeedrunPanel(new IdleController()).getWrappedPanel();
			Container bottom = (Container) ((BorderLayout) client.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
			for (Component footer : bottom.getComponents())
			{
				footer.setVisible(true);
			}
			// The client makes its window at least this tall.
			assertTrue(client.getMinimumSize().height < 50);
		});
	}

	@Test
	public void choosesALook() throws Exception
	{
		List<Look> chosen = new ArrayList<>();
		Look time = new Look(EnumSet.of(Section.TIMER), GraphType.GAP);
		SwingUtilities.invokeAndWait(() ->
		{
			LookChooser looks = new LookChooser(chosen::add);
			RouteOptions options = SplitsView.EMPTY.getPluginOptions();
			looks.show(options.withLook(time), "", List.of());
			int height = looks.getPreferredSize().height;
			looks.show(options.withLook(new Look(EnumSet.allOf(Section.class), GraphType.BOTH)), "", List.of());
			// No empty room under a small look.
			assertTrue(height + 100 < looks.getPreferredSize().height);
			looks.show(options.withLook(time), "", List.of());
			// The only part left.
			press(looks, Look.Part.TIMER.description);
			press(looks, Look.Part.GHOST.description);
			// Adds to the one before, even if the page did not follow yet.
			press(looks, Look.Part.SPLITS.description);
		});
		assertEquals(List.of(time.toggle(Look.Part.GHOST), time.toggle(Look.Part.GHOST).toggle(Look.Part.SPLITS)), chosen);
	}

	@Test
	public void goesOnToTheNextChoice()
	{
		List<RouteOptions> changes = new ArrayList<>();
		List<Look> looks = new ArrayList<>();
		OptionTiles tiles = new OptionTiles(changes::add, looks::add);
		RouteOptions chosen = new RouteOptions(null, SplitTimes.SEGMENT, null, Look.CLASSIC, null);
		tiles.show(chosen, new RouteOptions(TimeFormat.TICKS, SplitTimes.TOTAL, ComparisonSource.PERSONAL_BEST, Look.CLASSIC, 5));
		assertEquals(List.of(), changes);
		OptionTiles.Summary summary = (OptionTiles.Summary) tiles.getComponent(0);
		int closed = tiles.getPreferredSize().height;
		summary.doClick(0);
		assertTrue(tiles.getPreferredSize().height > closed);
		for (String title : List.of("Count in", "Split times", "Compare to"))
		{
			clickTile(tiles, title);
		}
		assertEquals(List.of(), looks);
		tiles.showLook(chosen.withTimeFormat(TimeFormat.TICKS).withComparison(ComparisonSource.AVERAGE).withRuns(5), "", List.of());
		assertEquals(List.of("Each split, in ticks", "Average of last 5", "6 of 10 parts shown"), summary.getLines());
		// Until there are that many.
		tiles.setFinished(2);
		assertEquals(List.of("Each split, in ticks", "Average of last 2", "6 of 10 parts shown"), summary.getLines());
		tiles.setFinished(1);
		assertEquals(List.of("Each split, in ticks", "Average", "6 of 10 parts shown"), summary.getLines());
		tiles.close();
		assertEquals(closed, tiles.getPreferredSize().height);
		// What was not chosen follows the settings of the plugin, and so does a choice that comes back to them.
		assertEquals(List.of(chosen.withTimeFormat(TimeFormat.TIME), chosen.withSplitTimes(null),
			chosen.withComparison(ComparisonSource.LAST_RUN)), changes);
	}

	@Test
	public void givesASpeedrunItsOwnLook() throws Exception
	{
		List<RouteOptions> changes = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> press(new SpeedrunPanel(new IdleController()
		{
			@Override
			public void setOptions(RouteOptions options)
			{
				changes.add(options);
			}
		}).getOptions(), Look.Part.GHOST.description));
		RouteOptions simple = RouteOptions.DEFAULT.withLook(Look.CLASSIC.toggle(Look.Part.GHOST));
		assertEquals(List.of(simple), changes);
		Gson gson = new Gson();
		assertEquals(simple, gson.fromJson(gson.toJson(simple), RouteOptions.class));
		assertTrue(simple.getLook().isValid());
		// Saved before a speedrun could have a look.
		assertEquals(RouteOptions.DEFAULT, gson.fromJson("{}", RouteOptions.class));
	}

	@Test
	public void changesTheLookOfAllSpeedrunsWhenTheyShareIt() throws Exception
	{
		List<Look> changes = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> press(new SpeedrunPanel(new IdleController()
		{
			@Override
			public boolean hasOwnLooks()
			{
				return false;
			}

			@Override
			public void setLook(Look look)
			{
				changes.add(look);
			}
		}).getOptions(), Look.Part.GHOST.description));
		assertEquals(List.of(Look.CLASSIC.toggle(Look.Part.GHOST)), changes);
	}

	@Test
	public void asksForTheSettingsTheFirstTime() throws Exception
	{
		List<Object> changes = new ArrayList<>();
		SwingUtilities.invokeAndWait(() ->
		{
			SpeedrunPanel panel = new SpeedrunPanel(new IdleController()
			{
				@Override
				public boolean isSetUp()
				{
					return changes.contains("done");
				}

				@Override
				public void finishSetUp()
				{
					changes.add("done");
				}

				@Override
				public void setLook(Look look)
				{
					changes.add(look);
				}

				@Override
				public void setOwnLooks(boolean ownLooks)
				{
					changes.add(ownLooks);
				}

				@Override
				public void setDefaults(RouteOptions defaults)
				{
					changes.add(defaults);
				}

				@Override
				public void setFinishEffect(Outcome outcome, FinishEffect effect)
				{
					changes.add(outcome + " " + effect.name());
				}
			});
			// Chosen already.
			press(panel, "Recommended");
			press(panel, "Override");
			press(panel, Look.Part.GHOST.description);
			click(panel, "Next");
			// Chosen already, so there is nothing to change.
			press(panel, "Your best run");
			press(panel, "Your average");
			click(panel, "Next");
			press(panel, "That split alone");
			click(panel, "Next");
			press(panel, "Just my time");
			click(panel, "Next");
			press(panel, "Speed lines");
			click(panel, "Next");
			press(panel, "Just my time");
			click(panel, "Done");
			// The questions are gone now.
			click(panel, "Next");
		});
		assertEquals(List.of(false, Look.CLASSIC.toggle(Look.Part.GHOST), RouteOptions.DEFAULT.withComparison(ComparisonSource.AVERAGE),
			RouteOptions.DEFAULT.withSplitTimes(SplitTimes.SEGMENT), "SLOWER NONE", "FASTER SPEED_LINES", "BEST NONE", "done"), changes);
	}

	@Test
	public void hasOnlySettingsInTheConfig()
	{
		// RuneLite answers null for any other method there, whatever its body says.
		for (Method method : SpeedrunConfig.class.getDeclaredMethods())
		{
			assertTrue(method.getName(), method.isSynthetic() || method.isAnnotationPresent(ConfigItem.class));
		}
	}

	@Test
	public void showsAnExampleWithTheSettingsOfThePlugin()
	{
		SplitsView example = ExampleRun.running(0, SplitsView.EMPTY);
		assertEquals(Run.Phase.RUNNING, example.getPhase());
		assertEquals(1, example.getSplits().size());
		assertEquals("PB", example.getComparisonName());
		assertEquals(2, ExampleRun.running(10_000_000_000L, SplitsView.EMPTY).getSplits().size());
		// It starts over instead of ending.
		assertEquals(example.getTicks(), ExampleRun.running(60_000_000_000L, SplitsView.EMPTY).getTicks());

		SplitsView one = ExampleRun.still("Herbiboar", List.of("Harvest"), SplitsView.EMPTY);
		assertEquals("Herbiboar", one.getRoute().getName());
		assertEquals(List.of("Harvest"), ExampleRun.getNames(one));
		assertEquals(List.of("A", "B", "C", "D"), ExampleRun.getNames(ExampleRun.still("", List.of("A", "B", "C", "D"), SplitsView.EMPTY)));
		assertEquals(List.of("A", "B", "C", "..."), ExampleRun.getNames(ExampleRun.still("", List.of("A", "B", "C", "D", "E"), SplitsView.EMPTY)));
		assertEquals(one.getElapsedMillis(), one.getElapsedMillis());

		SplitsView finished = ExampleRun.finished(Outcome.BEST, SplitsView.EMPTY);
		assertEquals(Run.Phase.FINISHED, finished.getPhase());
		assertEquals(4, finished.getSplits().size());
		assertEquals(SplitsPainter.GOLD, finished.getTimerColor());
		assertEquals(SplitsPainter.AVERAGE, ExampleRun.finished(Outcome.FASTER, SplitsView.EMPTY).getTimerColor());
		assertEquals("-3.6 vs personal best", ExampleRun.finish(Outcome.BEST, 0, SplitsView.EMPTY).getDetail());
		assertEquals("+9.0 vs personal best", ExampleRun.finish(Outcome.FASTER, 0, SplitsView.EMPTY).getDetail());
		assertEquals(655, ExampleRun.finished(Outcome.FASTER, SplitsView.EMPTY).getTicks());
		assertEquals(701, ExampleRun.finished(Outcome.SLOWER, SplitsView.EMPTY).getTicks());
	}

	@Test
	public void celebratesARunByItsAverage()
	{
		List<Split> average = List.of(new Split("a", 40), new Split("b", 100));
		assertEquals(Outcome.SLOWER, Outcome.of(101, false, average));
		assertEquals(Outcome.FASTER, Outcome.of(100, false, average));
		assertEquals(Outcome.BEST, Outcome.of(90, true, average));
		assertEquals(Outcome.SLOWER, Outcome.of(90, false, List.of()));
	}

	private static void click(Container parent, String text)
	{
		for (Component child : parent.getComponents())
		{
			if (child instanceof JButton && text.equals(((JButton) child).getText()))
			{
				((JButton) child).doClick(0);
				return;
			}
			if (child instanceof Container)
			{
				click((Container) child, text);
			}
		}
	}

	private static void clickTile(Container parent, String title)
	{
		for (Component child : parent.getComponents())
		{
			if (child instanceof JButton && title.equals(child.getName()))
			{
				((JButton) child).doClick(0);
			}
			else if (child instanceof Container)
			{
				clickTile((Container) child, title);
			}
		}
	}

	private static void press(Container parent, String tooltip)
	{
		for (Component child : parent.getComponents())
		{
			if (child instanceof JComponent && tooltip.equals(((JComponent) child).getToolTipText()))
			{
				child.dispatchEvent(new MouseEvent(child, MouseEvent.MOUSE_PRESSED, 0, 0, 1, 1, 1, false));
			}
			else if (child instanceof Container)
			{
				press((Container) child, tooltip);
			}
		}
	}

	/** Shows what there is before the client is ready, and does nothing. */
	private static class IdleController implements SpeedrunPanel.Controller
	{
		@Override
		public SplitsView getView()
		{
			return SplitsView.EMPTY;
		}

		@Override
		public void reset()
		{
		}

		@Override
		public void openSettings()
		{
		}

		@Override
		public void setLook(Look look)
		{
		}

		@Override
		public boolean hasOwnLooks()
		{
			return true;
		}

		@Override
		public void setOwnLooks(boolean ownLooks)
		{
		}

		@Override
		public boolean isSetUp()
		{
			return false;
		}

		@Override
		public void finishSetUp()
		{
		}

		@Override
		public void setDefaults(RouteOptions defaults)
		{
		}

		@Override
		public FinishEffect getFinishEffect(Outcome outcome)
		{
			return FinishEffect.LIGHT;
		}

		@Override
		public void setFinishEffect(Outcome outcome, FinishEffect effect)
		{
		}

		@Override
		public void select(Route route)
		{
		}

		@Override
		public void delete(Route route)
		{
		}

		@Override
		public void removeRun(List<Split> run)
		{
		}

		@Override
		public void setRecording(boolean on)
		{
		}

		@Override
		public void edit()
		{
		}

		@Override
		public void setRecordingPaused(boolean paused)
		{
		}

		@Override
		public List<GameEvent> getSeenEvents()
		{
			return List.of();
		}

		@Override
		public List<GameEvent> getUsedEvents()
		{
			return List.of();
		}

		@Override
		public void addToRecording(GameEvent event)
		{
		}

		@Override
		public void undoRecording()
		{
		}

		@Override
		public void save(String name, List<RecordedEvent> lines, List<String> otherStarts, RouteOptions options)
		{
		}

		@Override
		public void setMode(@Nullable RaidMode mode)
		{
		}

		@Override
		public void loadIcon(RecordedEvent line, Consumer<BufferedImage> onLoaded)
		{
		}

		@Override
		public void setOptions(RouteOptions options)
		{
		}

		@Override
		public void loadPicture(Route route, Consumer<BufferedImage> onLoaded)
		{
		}
	}

	@Test
	public void staysOnThePageAfterARun() throws Exception
	{
		SplitsView[] view = {ExampleRun.running(0, SplitsView.EMPTY)};
		SwingUtilities.invokeAndWait(() ->
		{
			SpeedrunPanel panel = new SpeedrunPanel(new IdleController()
			{
				@Override
				public SplitsView getView()
				{
					return view[0];
				}

				@Override
				public boolean isSetUp()
				{
					return true;
				}

				@Override
				public void reset()
				{
					view[0] = SplitsView.EMPTY;
				}
			});
			Component page = panel.getComponent(0);
			view[0] = ExampleRun.finished(Outcome.BEST, SplitsView.EMPTY);
			panel.onActivate();
			assertSame(page, panel.getComponent(0));
			view[0] = ExampleRun.running(0, SplitsView.EMPTY);
			panel.onActivate();
			click(panel, "Stop run");
			panel.onActivate();
			assertSame(page, panel.getComponent(0));
			panel.onDeactivate();
		});
	}

	@Test
	public void removesTheRunThatIsRightClicked()
	{
		List<List<Split>> removed = new ArrayList<>();
		FocusView focus = new FocusView(removed::add);
		SplitsView view = ExampleRun.finished(Outcome.BEST, SplitsView.EMPTY);
		focus.show(view);
		focus.setSize(205, focus.getPreferredSize().height);
		rightClick(focus, 26, 60);
		rightClick(focus, 205 - 26, 60);
		// The title of the graph is no time.
		rightClick(focus, 26, 5);
		List<List<Split>> history = view.getHistory();
		assertEquals(List.of(history.get(0), history.get(history.size() - 1)), removed);

		// Not while another run is compared with them.
		focus.show(ExampleRun.running(0, SplitsView.EMPTY));
		for (int y = 0; y < focus.getPreferredSize().height; y += 20)
		{
			rightClick(focus, 26, y);
		}
		assertEquals(2, removed.size());
	}

	private static void rightClick(Component component, int x, int y)
	{
		component.dispatchEvent(new MouseEvent(component, MouseEvent.MOUSE_PRESSED, 0, InputEvent.BUTTON3_DOWN_MASK, x, y, 1, true, MouseEvent.BUTTON3));
	}

	@Test
	public void changesOneSettingFromItsLine()
	{
		List<Object> changes = new ArrayList<>();
		SettingsPage page = new SettingsPage(new IdleController()
		{
			@Override
			public void setDefaults(RouteOptions defaults)
			{
				changes.add(defaults);
			}
		}, () -> changes.add("back"), () -> changes.add("wizard"));
		page.show(SplitsView.EMPTY);
		int closed = page.getPreferredSize().height;
		clickTile(page, "Race against");
		int three = page.getPreferredSize().height;
		assertTrue(three > closed);
		clickTile(page, "Your average");
		// Another one closes it, and has one answer less.
		clickTile(page, "Splits show");
		assertTrue(page.getPreferredSize().height > closed);
		assertTrue(page.getPreferredSize().height < three);
		clickTile(page, "Splits show");
		assertEquals(closed, page.getPreferredSize().height);
		clickTile(page, "Config wizard");
		assertEquals(List.of(RouteOptions.DEFAULT.withComparison(ComparisonSource.AVERAGE), "wizard"), changes);
	}

	@Test
	public void choosesHowManyRunsToKeep()
	{
		List<Integer> chosen = new ArrayList<>();
		RunsSlider slider = new RunsSlider(chosen::add);
		slider.setSize(213, 38);
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_PRESSED, 0, 0, 100, 27, 1, false));
		// The page is updated while the player drags.
		slider.show(5);
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_DRAGGED, 0, 0, 500, 27, 1, false));
		assertEquals(List.of(), chosen);
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_RELEASED, 0, 0, 500, 27, 1, false));
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_PRESSED, 0, 0, 0, 27, 1, false));
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_RELEASED, 0, 0, 0, 27, 1, false));
		assertEquals(List.of(25, 1), chosen);
	}

	@Test
	public void holdsOnToTheRunsItWouldErase()
	{
		List<Integer> chosen = new ArrayList<>();
		RunsSlider slider = new RunsSlider(chosen::add);
		slider.setSize(213, 38);
		slider.show(25);
		slider.setSaved(20);
		// Nothing is erased down to 20, and a click further to the left stops there.
		drag(slider, 5, 5);
		assertEquals(List.of(20), chosen);
		chosen.clear();

		slider.show(20);
		drag(slider, 150, 151 - RunsSlider.PULL);
		drag(slider, 150, 150 - RunsSlider.PULL);
		assertEquals(List.of(20, 19), chosen);
		chosen.clear();

		// Those are gone now, and going back before letting go keeps the others.
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_PRESSED, 0, 0, 100, 27, 1, false));
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_DRAGGED, 0, 0, 100 - 3 * RunsSlider.PULL, 27, 1, false));
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_DRAGGED, 0, 0, 100, 27, 1, false));
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_RELEASED, 0, 0, 100, 27, 1, false));
		drag(slider, 100, -5000);
		assertEquals(List.of(19, 1), chosen);
	}

	private static void drag(RunsSlider slider, int from, int to)
	{
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_PRESSED, 0, 0, from, 27, 1, false));
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_DRAGGED, 0, 0, to, 27, 1, false));
		slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_RELEASED, 0, 0, to, 27, 1, false));
	}
}
