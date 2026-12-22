package net.runelite.client.plugins.crabtracker;

import java.util.Locale;
import java.util.regex.Pattern;

/** The three crabs caught with crab traps, with their item IDs, XP and Hunter requirements. */
public enum CrabSpecies
{
	RED("Red crab", "Red", 21, 64, 0xF87171, new int[]{31671}),
	BLUE("Blue crab", "Blue", 48, 136, 0x60A5FA, new int[]{31674}),
	RAINBOW("Rainbow crab", "Rainbow", 77, 216, 0xE879F9, new int[]{31677, 31680, 31683});

	/** Unambiguous "Crab trap (full)" object IDs (Red, Blue, Rainbow A/B/C). */
	static final int FULL_TRAP_RED = 58908;
	static final int FULL_TRAP_BLUE = 58909;
	static final int FULL_TRAP_RAINBOW_FIRST = 58910;
	static final int FULL_TRAP_RAINBOW_LAST = 58912;

	/**
	 * Per-location trap objects that morph between empty/baited/full through their varbit
	 * (see RuneLite's HunterPlugin): 5 Pandemonium traps, 5 Great Conch north, 5 Great Conch
	 * east and 5 Crown Jewel traps.
	 */
	static final int LOCATION_TRAP_FIRST = 58884;
	static final int LOCATION_TRAP_LAST = 58903;

	private static final Pattern TAGS = Pattern.compile("<[^>]*>");

	private final String displayName;
	private final String shortName;
	private final int levelRequired;
	private final int xpPerCatch;
	private final int rgb;
	private final int[] itemIds;

	CrabSpecies(String displayName, String shortName, int levelRequired, int xpPerCatch, int rgb, int[] itemIds)
	{
		this.displayName = displayName;
		this.shortName = shortName;
		this.levelRequired = levelRequired;
		this.xpPerCatch = xpPerCatch;
		this.rgb = rgb;
		this.itemIds = itemIds;
	}

	public String displayName()
	{
		return displayName;
	}

	public String shortName()
	{
		return shortName;
	}

	public int levelRequired()
	{
		return levelRequired;
	}

	public int xpPerCatch()
	{
		return xpPerCatch;
	}

	public int rgb()
	{
		return rgb;
	}

	public int[] itemIds()
	{
		return itemIds.clone();
	}

	/** True when this inventory item is any colour variant of this crab. */
	public boolean matchesItem(int itemId)
	{
		for (int id : itemIds)
		{
			if (id == itemId)
			{
				return true;
			}
		}
		return false;
	}

	/** Crab species for a Red/Blue/Rainbow crab inventory item, or null for anything else. */
	public static CrabSpecies fromItemId(int itemId)
	{
		for (CrabSpecies species : values())
		{
			if (species.matchesItem(itemId))
			{
				return species;
			}
		}
		return null;
	}

	/**
	 * Species whose full trap this object ID can represent, or null when unknown.
	 * The shared full-trap IDs are unambiguous; the per-location IDs are grouped by island.
	 */
	public static CrabSpecies fromFullTrapObjectId(int objectId)
	{
		if (objectId == FULL_TRAP_RED || between(objectId, 58884, 58888))
		{
			return RED;
		}
		if (objectId == FULL_TRAP_BLUE || between(objectId, 58889, 58898))
		{
			return BLUE;
		}
		if (between(objectId, FULL_TRAP_RAINBOW_FIRST, FULL_TRAP_RAINBOW_LAST) || between(objectId, 58899, 58903))
		{
			return RAINBOW;
		}
		return null;
	}

	/** True when any known full crab trap object could have this ID. */
	public static boolean isKnownTrapObjectId(int objectId)
	{
		return fromFullTrapObjectId(objectId) != null;
	}

	/**
	 * Recognises the "Empty" click on a full crab trap. The full-trap menu entry is
	 * "Crab trap (full)" (RuneScape colour tags are stripped); the shared full object IDs are
	 * accepted even if the target text is formatted differently by the client.
	 */
	public static boolean isFullTrapEmptyClick(String option, String target, int objectId)
	{
		if (option == null || !"empty".equalsIgnoreCase(option.trim()))
		{
			return false;
		}
		String clean = target == null ? "" : TAGS.matcher(target).replaceAll(" ").toLowerCase(Locale.ROOT);
		clean = clean.replaceAll("\\s+", " ").trim();
		if (clean.contains("crab trap") && clean.contains("full"))
		{
			return true;
		}
		return objectId >= FULL_TRAP_RED && objectId <= FULL_TRAP_RAINBOW_LAST;
	}

	private static boolean between(int value, int low, int high)
	{
		return value >= low && value <= high;
	}
}
