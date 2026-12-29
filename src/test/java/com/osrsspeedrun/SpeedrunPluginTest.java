package com.osrsspeedrun;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class SpeedrunPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(PluginReloader.loadPluginClass());
		new PluginReloader().start();
		RuneLite.main(args);
	}
}
