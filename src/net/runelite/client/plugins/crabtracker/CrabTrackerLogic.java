package net.runelite.client.plugins.crabtracker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.function.LongSupplier;
import net.runelite.api.Experience;

/**
 * Session and lifetime accounting for crab trapping.
 *
 * A catch is credited only when a crab item appears in the inventory shortly after the player
 * clicked "Empty" on a full crab trap. Inventory changes without a recent full-trap click (bank
 * withdrawals, picking up dropped crabs) are ignored, so the counters reflect crabs actually
 * emptied from traps.
 */
final class CrabTrackerLogic
{
	static final long DEFAULT_PENDING_TTL_MS = 5_000L;
	private static final long DUPLICATE_CLICK_WINDOW_MS = 350L;
	private static final long MIN_RATE_WINDOW_MS = 1_000L;
	private static final int MAX_PENDING = 32;
	private static final int SPECIES = CrabSpecies.values().length;

	private final long pendingTtlMs;
	private final LongSupplier clock;

	private final EnumMap<CrabSpecies, Long> sessionCounts = new EnumMap<>(CrabSpecies.class);
	private final EnumMap<CrabSpecies, Long> lifetimeCounts = new EnumMap<>(CrabSpecies.class);
	private final ArrayDeque<PendingEmpty> pending = new ArrayDeque<>();

	private int[] inventory;
	private long hunterXp;
	private int hunterLevel = 1;
	private boolean hunterKnown;
	private boolean loggedIn;
	private long sessionStartMs;
	private long lastCatchMs;
	private CrabSpecies lastCaught;

	CrabTrackerLogic()
	{
		this(DEFAULT_PENDING_TTL_MS, System::currentTimeMillis);
	}

	CrabTrackerLogic(long pendingTtlMs, LongSupplier clock)
	{
		this.pendingTtlMs = Math.max(1L, pendingTtlMs);
		this.clock = clock;
		for (CrabSpecies species : CrabSpecies.values())
		{
			sessionCounts.put(species, 0L);
			lifetimeCounts.put(species, 0L);
		}
	}

	// ------------------------------------------------------------------ state input

	synchronized void setLoggedIn(boolean loggedIn)
	{
		this.loggedIn = loggedIn;
		if (!loggedIn)
		{
			hunterKnown = false;
			inventory = null;
			pending.clear();
		}
	}

	synchronized boolean isLoggedIn()
	{
		return loggedIn;
	}

	synchronized void updateHunter(long xp, int level)
	{
		hunterXp = Math.max(0L, Math.min(xp, 200_000_000L));
		if (level >= 1 && level <= 99)
		{
			hunterLevel = level;
		}
		else
		{
			hunterLevel = Experience.getLevelForXp((int) hunterXp);
		}
		hunterKnown = true;
	}

	synchronized void setInventoryBaseline(int red, int blue, int rainbow)
	{
		inventory = new int[]{Math.max(0, red), Math.max(0, blue), Math.max(0, rainbow)};
	}

	/**
	 * Records a click that may fill a pending catch. Returns true when the click was recognised
	 * as emptying a full crab trap.
	 */
	synchronized boolean onMenuOptionClicked(String option, String target, int objectId)
	{
		return onMenuOptionClicked(option, target, objectId, Long.MIN_VALUE);
	}

	/**
	 * Records a click that may fill a pending catch, using the trap's scene location to tell two
	 * different traps sharing a full-trap object ID apart. Only a repeat click on the same object
	 * at the same location inside {@link #DUPLICATE_CLICK_WINDOW_MS} is treated as a duplicate.
	 */
	synchronized boolean onMenuOptionClicked(String option, String target, int objectId, long trapLocationKey)
	{
		if (!CrabSpecies.isFullTrapEmptyClick(option, target, objectId))
		{
			return false;
		}
		long now = clock.getAsLong();
		prunePending(now);
		for (PendingEmpty existing : pending)
		{
			if (existing.objectId == objectId && existing.locationKey == trapLocationKey
				&& now - existing.atMs <= DUPLICATE_CLICK_WINDOW_MS)
			{
				return true;
			}
		}
		pending.addLast(new PendingEmpty(now, objectId, trapLocationKey, CrabSpecies.fromFullTrapObjectId(objectId)));
		while (pending.size() > MAX_PENDING)
		{
			pending.removeFirst();
		}
		return true;
	}

	/**
	 * Feeds the current inventory totals of each crab item. Positive deltas are matched against
	 * recent full-trap clicks; returns the species caught in this update (possibly empty).
	 */
	synchronized List<CrabSpecies> onInventoryChanged(int red, int blue, int rainbow)
	{
		int[] current = new int[]{Math.max(0, red), Math.max(0, blue), Math.max(0, rainbow)};
		if (inventory == null)
		{
			inventory = current;
			return Collections.emptyList();
		}
		long now = clock.getAsLong();
		prunePending(now);

		int[] delta = new int[SPECIES];
		for (int i = 0; i < SPECIES; i++)
		{
			delta[i] = Math.max(0, current[i] - inventory[i]);
		}
		inventory = current;
		if (pending.isEmpty() || (delta[0] == 0 && delta[1] == 0 && delta[2] == 0))
		{
			return Collections.emptyList();
		}

		List<CrabSpecies> caught = new ArrayList<>();
		CrabSpecies[] species = CrabSpecies.values();

		// First match pending clicks whose trap object identified the crab species.
		for (Iterator<PendingEmpty> it = pending.iterator(); it.hasNext(); )
		{
			PendingEmpty click = it.next();
			if (click.expected == null)
			{
				continue;
			}
			int idx = click.expected.ordinal();
			if (delta[idx] > 0)
			{
				delta[idx]--;
				it.remove();
				recordCatch(click.expected, now);
				caught.add(click.expected);
			}
		}

		// Then let any remaining pending click take whatever crab actually arrived (covers a
		// morphing per-location object ID or a target-only match with unknown object ID).
		for (int i = 0; i < SPECIES; i++)
		{
			while (delta[i] > 0 && !pending.isEmpty())
			{
				pending.removeFirst();
				delta[i]--;
				recordCatch(species[i], now);
				caught.add(species[i]);
			}
		}
		return caught;
	}

	private void recordCatch(CrabSpecies species, long now)
	{
		if (sessionStartMs == 0L)
		{
			sessionStartMs = now;
		}
		sessionCounts.put(species, sessionCounts.get(species) + 1L);
		lifetimeCounts.put(species, lifetimeCounts.get(species) + 1L);
		lastCaught = species;
		lastCatchMs = now;
	}

	private void prunePending(long now)
	{
		while (!pending.isEmpty() && now - pending.peekFirst().atMs > pendingTtlMs)
		{
			pending.removeFirst();
		}
	}

	// ------------------------------------------------------------------ resets / persistence

	synchronized void resetSession()
	{
		for (CrabSpecies species : CrabSpecies.values())
		{
			sessionCounts.put(species, 0L);
		}
		sessionStartMs = 0L;
		lastCatchMs = 0L;
		lastCaught = null;
		pending.clear();
	}

	synchronized void resetLifetime()
	{
		for (CrabSpecies species : CrabSpecies.values())
		{
			lifetimeCounts.put(species, 0L);
		}
	}

	synchronized void loadLifetime(EnumMap<CrabSpecies, Long> counts)
	{
		for (CrabSpecies species : CrabSpecies.values())
		{
			Long value = counts == null ? null : counts.get(species);
			lifetimeCounts.put(species, value == null ? 0L : Math.max(0L, value));
		}
	}

	synchronized EnumMap<CrabSpecies, Long> lifetimeSnapshot()
	{
		return new EnumMap<>(lifetimeCounts);
	}

	// ------------------------------------------------------------------ reads

	synchronized long sessionCount(CrabSpecies species)
	{
		return sessionCounts.getOrDefault(species, 0L);
	}

	synchronized long sessionTotal()
	{
		long total = 0L;
		for (long value : sessionCounts.values())
		{
			total += value;
		}
		return total;
	}

	synchronized long lifetimeCount(CrabSpecies species)
	{
		return lifetimeCounts.getOrDefault(species, 0L);
	}

	synchronized long lifetimeTotal()
	{
		long total = 0L;
		for (long value : lifetimeCounts.values())
		{
			total += value;
		}
		return total;
	}

	synchronized CrabSpecies lastCaught()
	{
		return lastCaught;
	}

	synchronized long lastCatchMs()
	{
		return lastCatchMs;
	}

	synchronized boolean hunterKnown()
	{
		return hunterKnown;
	}

	synchronized int hunterLevel()
	{
		return hunterLevel;
	}

	synchronized long hunterXp()
	{
		return hunterXp;
	}

	synchronized long xpGained()
	{
		long xp = 0L;
		for (CrabSpecies species : CrabSpecies.values())
		{
			xp += sessionCounts.getOrDefault(species, 0L) * species.xpPerCatch();
		}
		return xp;
	}

	/** XP still needed for the next Hunter level, or 0 at level 99. */
	synchronized long xpRemainingToNextLevel()
	{
		if (!hunterKnown || hunterLevel >= 99)
		{
			return 0L;
		}
		long next = Experience.getXpForLevel(hunterLevel + 1);
		return Math.max(0L, next - hunterXp);
	}

	/** Catches of the given species needed to reach the next Hunter level at current XP. */
	synchronized long catchesToNextLevel(CrabSpecies species)
	{
		if (!hunterKnown || hunterLevel >= 99)
		{
			return 0L;
		}
		long remaining = xpRemainingToNextLevel();
		if (remaining <= 0L)
		{
			return 0L;
		}
		return (remaining + species.xpPerCatch() - 1L) / species.xpPerCatch();
	}

	/**
	 * Estimated milliseconds until the next Hunter level at the current session XP/hour, or -1
	 * when there is no catch rate yet (or Hunter level is unknown).
	 */
	synchronized long timeToNextLevelMs()
	{
		if (!hunterKnown || hunterLevel >= 99)
		{
			return 0L;
		}
		double xpPerHour = xpPerHour();
		if (xpPerHour <= 0.0)
		{
			return -1L;
		}
		long remaining = xpRemainingToNextLevel();
		if (remaining <= 0L)
		{
			return 0L;
		}
		return (long) Math.ceil(remaining / xpPerHour * 3_600_000.0);
	}

	/** Fraction of the way through the current Hunter level (0..1; 1 at level 99). */
	synchronized double hunterProgress()
	{
		if (!hunterKnown)
		{
			return 0.0;
		}
		if (hunterLevel >= 99)
		{
			return 1.0;
		}
		long base = Experience.getXpForLevel(hunterLevel);
		long next = Experience.getXpForLevel(hunterLevel + 1);
		if (next <= base)
		{
			return 0.0;
		}
		double progress = (hunterXp - base) / (double) (next - base);
		return Math.max(0.0, Math.min(1.0, progress));
	}

	synchronized long sessionElapsedMs()
	{
		if (sessionStartMs == 0L)
		{
			return 0L;
		}
		return Math.max(0L, clock.getAsLong() - sessionStartMs);
	}

	synchronized double catchesPerHour()
	{
		return perHour(sessionTotal(), sessionElapsedMs());
	}

	synchronized double speciesPerHour(CrabSpecies species)
	{
		return perHour(sessionCount(species), sessionElapsedMs());
	}

	synchronized double xpPerHour()
	{
		return perHour(xpGained(), sessionElapsedMs());
	}

	static double perHour(long amount, long elapsedMs)
	{
		if (amount <= 0L || elapsedMs < MIN_RATE_WINDOW_MS)
		{
			return 0.0;
		}
		return amount * 3_600_000.0 / elapsedMs;
	}

	synchronized int pendingCount()
	{
		prunePending(clock.getAsLong());
		return pending.size();
	}

	private static final class PendingEmpty
	{
		final long atMs;
		final int objectId;
		final long locationKey;
		final CrabSpecies expected;

		PendingEmpty(long atMs, int objectId, long locationKey, CrabSpecies expected)
		{
			this.atMs = atMs;
			this.objectId = objectId;
			this.locationKey = locationKey;
			this.expected = expected;
		}
	}

}
