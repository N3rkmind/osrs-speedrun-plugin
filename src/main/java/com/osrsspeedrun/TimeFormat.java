package com.osrsspeedrun;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Constants;

/**
 * How times are shown. They are always counted in game ticks, so changing this does not affect saved records.
 */
@RequiredArgsConstructor
public enum TimeFormat
{
	TIME("Time")
	{
		@Override
		String ticks(int ticks)
		{
			return millis((long) ticks * Constants.GAME_TICK_LENGTH);
		}

		@Override
		String delta(int ticks)
		{
			long tenths = Math.abs((long) ticks) * Constants.GAME_TICK_LENGTH / 100;
			String sign = ticks < 0 ? "-" : "+";
			return tenths < 600
				? String.format(Locale.ROOT, "%s%d.%d", sign, tenths / 10, tenths % 10)
				: sign + millis(tenths * 100);
		}

		@Override
		String elapsed(SplitsView view)
		{
			return millis(view.getElapsedMillis());
		}

		@Override
		String elapsedSince(SplitsView view, int start)
		{
			return millis(view.getElapsedMillis() - (long) start * Constants.GAME_TICK_LENGTH);
		}
	},
	TICKS("Game ticks")
	{
		@Override
		String ticks(int ticks)
		{
			return Integer.toString(ticks);
		}

		@Override
		String delta(int ticks)
		{
			return (ticks < 0 ? "" : "+") + ticks;
		}

		@Override
		String elapsed(SplitsView view)
		{
			return ticks(view.getTicks());
		}

		@Override
		String elapsedSince(SplitsView view, int start)
		{
			return ticks(view.getTicks() - start);
		}
	};

	private final String displayName;

	abstract String ticks(int ticks);

	abstract String delta(int ticks);

	/**
	 * @return the text of the running timer
	 */
	abstract String elapsed(SplitsView view);

	/**
	 * @param start in ticks since the start of the run
	 */
	abstract String elapsedSince(SplitsView view, int start);

	/**
	 * @return the time spent so far on the current split alone
	 */
	String elapsedSplit(SplitsView view)
	{
		return elapsedSince(view, view.getSplitStart());
	}

	@Override
	public String toString()
	{
		return displayName;
	}

	private static String millis(long millis)
	{
		long tenths = millis / 100;
		long hours = tenths / 36_000;
		long minutes = tenths / 600 % 60;
		long seconds = tenths / 10 % 60;
		return hours > 0
			? String.format(Locale.ROOT, "%d:%02d:%02d.%d", hours, minutes, seconds, tenths % 10)
			: String.format(Locale.ROOT, "%d:%02d.%d", minutes, seconds, tenths % 10);
	}
}
