package net.runelite.client.plugins.crabtracker;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Properties;

/** Loads and saves lifetime crab totals in ~/.runelite/crab-tracker.properties. */
final class CrabTrackerStore
{
	private final File file;

	CrabTrackerStore()
	{
		this(new File(System.getProperty("user.home", "."), ".runelite/crab-tracker.properties"));
	}

	CrabTrackerStore(File file)
	{
		this.file = file;
	}

	File file()
	{
		return file;
	}

	synchronized EnumMap<CrabSpecies, Long> load()
	{
		EnumMap<CrabSpecies, Long> counts = new EnumMap<>(CrabSpecies.class);
		for (CrabSpecies species : CrabSpecies.values())
		{
			counts.put(species, 0L);
		}
		if (!file.isFile())
		{
			return counts;
		}
		Properties props = new Properties();
		try (java.io.InputStream in = Files.newInputStream(file.toPath()))
		{
			props.load(in);
		}
		catch (IOException e)
		{
			System.err.println("CrabTracker: could not read lifetime totals: " + e);
			return counts;
		}
		for (CrabSpecies species : CrabSpecies.values())
		{
			String raw = props.getProperty(species.name().toLowerCase(Locale.ROOT));
			if (raw == null)
			{
				continue;
			}
			try
			{
				long value = Long.parseLong(raw.trim());
				counts.put(species, Math.max(0L, value));
			}
			catch (NumberFormatException ignored)
			{
			}
		}
		return counts;
	}

	synchronized void save(EnumMap<CrabSpecies, Long> counts)
	{
		StringBuilder text = new StringBuilder("# Crab Tracker lifetime totals\n");
		for (CrabSpecies species : CrabSpecies.values())
		{
			long value = counts == null ? 0L : Math.max(0L, counts.getOrDefault(species, 0L));
			text.append(species.name().toLowerCase(Locale.ROOT)).append('=').append(value).append('\n');
		}
		try
		{
			Path path = file.toPath().toAbsolutePath();
			Path parent = path.getParent();
			if (parent != null)
			{
				Files.createDirectories(parent);
			}
			Path tmp = path.resolveSibling(path.getFileName().toString() + ".tmp");
			Files.write(tmp, text.toString().getBytes(StandardCharsets.UTF_8));
			try
			{
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			}
			catch (AtomicMoveNotSupportedException e)
			{
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
			}
		}
		catch (IOException e)
		{
			System.err.println("CrabTracker: could not save lifetime totals: " + e);
		}
	}
}
