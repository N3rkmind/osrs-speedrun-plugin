package com.osrsspeedrun;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class SpeedrunPanelTest
{
	@Test
	public void opensBeforeAnyRouteIsLoaded() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> new SpeedrunPanel(new IdleController()));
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
		public boolean isResultOverGame()
		{
			return false;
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
		public void choose(@Nullable Look.Preset preset)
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
		public void removeLastRun()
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
		public void addToRecording(GameEvent event)
		{
		}

		@Override
		public void undoRecording()
		{
		}

		@Override
		public void save(String name, List<RecordedEvent> lines, RouteOptions options)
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
}
