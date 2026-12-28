package com.osrsspeedrun;

import com.google.inject.Injector;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.SwingUtilities;
import net.runelite.client.RuneLite;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ExternalPluginsChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ReflectUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development only: swaps the plugin for its newly compiled version while the test client stays open and logged in.
 * It is in the test sources, so it is never part of the published plugin.
 *
 * <p>Run {@code ./gradlew reload} to compile and swap. The swap waits for the end of a run being timed.
 */
class PluginReloader
{
	private static final Logger log = LoggerFactory.getLogger(PluginReloader.class);
	private static final Path CLASSES = Paths.get("build", "classes", "java", "main");
	private static final Path TRIGGER = Paths.get("build", "reload");

	private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(task ->
	{
		Thread thread = new Thread(task, "plugin-reloader");
		thread.setDaemon(true);
		return thread;
	});
	private FileTime lastTrigger = readTrigger();

	void start()
	{
		executor.scheduleWithFixedDelay(this::check, 1, 1, TimeUnit.SECONDS);
	}

	/**
	 * Loads the compiled plugin all at once, so that compiling again does not affect the version that is running.
	 */
	static Class<? extends Plugin> loadPluginClass() throws IOException, ClassNotFoundException
	{
		return new SnapshotClassLoader(CLASSES).loadClass(SpeedrunPlugin.class.getName()).asSubclass(Plugin.class);
	}

	private void check()
	{
		FileTime trigger = readTrigger();
		if (trigger.equals(lastTrigger))
		{
			return;
		}
		try
		{
			boolean[] swapped = new boolean[1];
			SwingUtilities.invokeAndWait(() -> swapped[0] = swap());
			if (swapped[0])
			{
				lastTrigger = trigger;
			}
		}
		catch (Exception | LinkageError e)
		{
			// Not tried again until the next compile.
			lastTrigger = trigger;
			log.error("Could not reload the plugin", e);
		}
	}

	/**
	 * @return false if a run is being timed, so the swap has to wait
	 */
	private static boolean swap()
	{
		Injector injector = RuneLite.getInjector();
		PluginManager pluginManager = injector.getInstance(PluginManager.class);
		List<Plugin> old = pluginManager.getPlugins().stream()
			.filter(plugin -> plugin.getClass().getName().equals(SpeedrunPlugin.class.getName()))
			.collect(Collectors.toList());
		List<Plugin> loaded = List.of();
		try
		{
			if (old.stream().anyMatch(PluginReloader::isTiming))
			{
				return false;
			}

			// The old version is stopped only once the new one is known to load.
			loaded = pluginManager.loadPlugins(List.of(loadPluginClass()), null);
			if (loaded.isEmpty())
			{
				log.error("The new version did not load, so the old one stays");
				return true;
			}
			pluginManager.loadDefaultPluginConfiguration(loaded);
			boolean wasOpen = false;
			boolean wasEnabled = old.stream().anyMatch(pluginManager::isPluginEnabled);
			for (Plugin plugin : old)
			{
				NavigationButton button = getNavButton(plugin);
				wasOpen |= button != null && button.getPanel().isShowing();
				pluginManager.stopPlugin(plugin);
				// Two versions share a name, so RuneLite would see a conflict and turn the plugin off.
				pluginManager.remove(plugin);
			}
			for (Plugin plugin : loaded)
			{
				if (!pluginManager.startPlugin(plugin))
				{
					log.warn("The new version is loaded but turned off in the plugin list");
				}
				else if (wasOpen)
				{
					injector.getInstance(ClientToolbar.class).openPanel(getNavButton(plugin));
				}
			}
			if (wasEnabled)
			{
				// RuneLite was seen turning the plugin off after a swap, which would keep the next version from starting.
				List<Plugin> started = loaded;
				SwingUtilities.invokeLater(() -> started.forEach(plugin -> pluginManager.setPluginEnabled(plugin, true)));
			}
			log.info("Plugin reloaded");
		}
		catch (Exception | LinkageError e)
		{
			log.error("The new version did not start, so the old one is back", e);
			loaded.forEach(pluginManager::remove);
			restart(pluginManager, old);
		}
		injector.getInstance(EventBus.class).post(new ExternalPluginsChanged());
		return true;
	}

	private static void restart(PluginManager pluginManager, List<Plugin> plugins)
	{
		for (Plugin plugin : plugins)
		{
			try
			{
				if (!pluginManager.getPlugins().contains(plugin))
				{
					pluginManager.add(plugin);
				}
				pluginManager.startPlugin(plugin);
			}
			catch (Exception e)
			{
				log.error("Could not restart the old version", e);
			}
		}
	}

	private static NavigationButton getNavButton(Plugin plugin) throws ReflectiveOperationException
	{
		Field field = plugin.getClass().getDeclaredField("navButton");
		field.setAccessible(true);
		return (NavigationButton) field.get(plugin);
	}

	private static boolean isTiming(Plugin plugin)
	{
		try
		{
			// Another class loader made this class, so it cannot be cast. Only this development tool uses reflection.
			Method isTiming = plugin.getClass().getDeclaredMethod("isTiming");
			isTiming.setAccessible(true);
			return (boolean) isTiming.invoke(plugin);
		}
		catch (ReflectiveOperationException e)
		{
			log.warn("Could not tell whether a run is being timed", e);
			return false;
		}
	}

	private static FileTime readTrigger()
	{
		try
		{
			return Files.getLastModifiedTime(TRIGGER);
		}
		catch (IOException e)
		{
			return FileTime.fromMillis(0);
		}
	}

	private static class SnapshotClassLoader extends ClassLoader implements ReflectUtil.PrivateLookupableClassLoader
	{
		private final Map<String, byte[]> classes = new HashMap<>();
		private MethodHandles.Lookup lookup;

		private SnapshotClassLoader(Path directory) throws IOException
		{
			super(PluginReloader.class.getClassLoader());
			try (Stream<Path> files = Files.walk(directory))
			{
				for (Path file : files.filter(path -> path.toString().endsWith(".class")).collect(Collectors.toList()))
				{
					String name = directory.relativize(file).toString().replace('\\', '.').replace('/', '.');
					classes.put(name.substring(0, name.length() - ".class".length()), Files.readAllBytes(file));
				}
			}
			// The event bus needs this to call the plugin's subscribers, as for plugins from the Plugin Hub.
			ReflectUtil.installLookupHelper(this);
		}

		@Override
		public Class<?> defineClass0(String name, byte[] bytes, int offset, int length)
		{
			return defineClass(name, bytes, offset, length);
		}

		@Override
		public MethodHandles.Lookup getLookup()
		{
			return lookup;
		}

		@Override
		public void setLookup(MethodHandles.Lookup lookup)
		{
			this.lookup = lookup;
		}

		@Override
		protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException
		{
			byte[] bytes = classes.get(name);
			if (bytes == null)
			{
				return super.loadClass(name, resolve);
			}
			synchronized (getClassLoadingLock(name))
			{
				Class<?> loaded = findLoadedClass(name);
				return loaded != null ? loaded : defineClass(name, bytes, 0, bytes.length);
			}
		}
	}
}
