package com.osrsspeedrun;

import java.util.Locale;
import lombok.experimental.UtilityClass;
import net.runelite.api.Constants;

@UtilityClass
class TimeFormat
{
	static String ticks(int ticks)
	{
		return millis((long) ticks * Constants.GAME_TICK_LENGTH);
	}

	static String millis(long millis)
	{
		long tenths = millis / 100;
		long hours = tenths / 36_000;
		long minutes = tenths / 600 % 60;
		long seconds = tenths / 10 % 60;
		return hours > 0
			? String.format(Locale.ROOT, "%d:%02d:%02d.%d", hours, minutes, seconds, tenths % 10)
			: String.format(Locale.ROOT, "%d:%02d.%d", minutes, seconds, tenths % 10);
	}

	static String delta(int ticks)
	{
		long tenths = Math.abs((long) ticks) * Constants.GAME_TICK_LENGTH / 100;
		String sign = ticks < 0 ? "-" : "+";
		return tenths < 600
			? String.format(Locale.ROOT, "%s%d.%d", sign, tenths / 10, tenths % 10)
			: sign + millis(tenths * 100);
	}
}
