package net.runelite.client.plugins.crabtracker;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.function.LongSupplier;
import net.runelite.api.Experience;

/** Dependency-free checks for the crab tracking logic, persistence and formatting. */
public final class CrabTrackerLogicTest
{
	private static int checks;

	public static void main(String[] args) throws Exception
	{
		speciesData();
		menuMatching();
		redCatchFromFullTrap();
		blueCatchFromPerLocationTrap();
		rainbowCatchFromFullTrap();
		nonCrabInventoryChangesIgnored();
		pendingExpires();
		unknownTrapFallsBackToInventorySpecies();
		duplicateClickIsDeduplicated();
		sharedFullTrapIdDifferentLocationsNotDeduplicated();
		multiplePendingClicksMatchSeparately();
		baselineFirstInventoryChangeIgnored();
		hunterProgressAndCatchesToNextLevel();
		ratesAndTimeToNextLevel();
		maxedHunter();
		resetSessionKeepsLifetime();
		lifetimeLoadAndReset();
		storeRoundTrip();
		formatting();
		System.out.println("CrabTrackerLogicTest: " + checks + " checks passed");
	}

	private static void speciesData()
	{
		check(CrabSpecies.RED.matchesItem(31671), "Red crab item ID");
		check(CrabSpecies.BLUE.matchesItem(31674), "Blue crab item ID");
		check(CrabSpecies.RAINBOW.matchesItem(31677), "Rainbow crab item ID A");
		check(CrabSpecies.RAINBOW.matchesItem(31680), "Rainbow crab item ID B");
		check(CrabSpecies.RAINBOW.matchesItem(31683), "Rainbow crab item ID C");
		check(CrabSpecies.fromItemId(31671) == CrabSpecies.RED, "fromItemId red");
		check(CrabSpecies.fromItemId(31674) == CrabSpecies.BLUE, "fromItemId blue");
		check(CrabSpecies.fromItemId(31683) == CrabSpecies.RAINBOW, "fromItemId rainbow");
		check(CrabSpecies.fromItemId(31672) == null, "fromItemId other");
		check(CrabSpecies.RED.xpPerCatch() == 64, "red XP");
		check(CrabSpecies.BLUE.xpPerCatch() == 136, "blue XP");
		check(CrabSpecies.RAINBOW.xpPerCatch() == 216, "rainbow XP");
		check(CrabSpecies.RED.levelRequired() == 21, "red level");
		check(CrabSpecies.BLUE.levelRequired() == 48, "blue level");
		check(CrabSpecies.RAINBOW.levelRequired() == 77, "rainbow level");

		check(CrabSpecies.fromFullTrapObjectId(58908) == CrabSpecies.RED, "full object red");
		check(CrabSpecies.fromFullTrapObjectId(58909) == CrabSpecies.BLUE, "full object blue");
		check(CrabSpecies.fromFullTrapObjectId(58910) == CrabSpecies.RAINBOW, "full object rainbow A");
		check(CrabSpecies.fromFullTrapObjectId(58911) == CrabSpecies.RAINBOW, "full object rainbow B");
		check(CrabSpecies.fromFullTrapObjectId(58912) == CrabSpecies.RAINBOW, "full object rainbow C");
		check(CrabSpecies.fromFullTrapObjectId(58884) == CrabSpecies.RED, "Pandemonium trap red");
		check(CrabSpecies.fromFullTrapObjectId(58888) == CrabSpecies.RED, "Pandemonium trap 5 red");
		check(CrabSpecies.fromFullTrapObjectId(58889) == CrabSpecies.BLUE, "Conch north trap blue");
		check(CrabSpecies.fromFullTrapObjectId(58898) == CrabSpecies.BLUE, "Conch east trap 5 blue");
		check(CrabSpecies.fromFullTrapObjectId(58899) == CrabSpecies.RAINBOW, "Crown Jewel trap rainbow");
		check(CrabSpecies.fromFullTrapObjectId(58903) == CrabSpecies.RAINBOW, "Crown Jewel trap 5 rainbow");
		check(CrabSpecies.fromFullTrapObjectId(58905) == null, "empty trap object is not full");
		check(CrabSpecies.fromFullTrapObjectId(58906) == null, "baited trap object is not full");
	}

	private static void menuMatching()
	{
		check(CrabSpecies.isFullTrapEmptyClick("Empty", "<col=ff9040>Crab trap (full)</col>", 58908), "tagged full target");
		check(CrabSpecies.isFullTrapEmptyClick("empty", "Crab trap (full)", 0), "plain full target");
		check(CrabSpecies.isFullTrapEmptyClick("Empty", "<col=ff9040>Crab trap (full)</col>", 58884), "base trap id with target");
		check(CrabSpecies.isFullTrapEmptyClick("Empty", "Something else", 58909), "full object id accepted");
		check(!CrabSpecies.isFullTrapEmptyClick("Bait", "Crab trap (full)", 58908), "wrong option rejected");
		check(!CrabSpecies.isFullTrapEmptyClick("Empty", "Crab trap (empty)", 0), "empty trap target rejected");
		check(!CrabSpecies.isFullTrapEmptyClick("Empty", "Crab trap (baited)", 0), "baited trap target rejected");
		check(!CrabSpecies.isFullTrapEmptyClick(null, null, 0), "null menu rejected");
	}

	private static void redCatchFromFullTrap()
	{
		FakeClock clock = new FakeClock(1_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(1, 0, 0);
		check(logic.onMenuOptionClicked("Empty", "<col=ff9040>Crab trap (full)</col>", 58908), "red click accepted");
		clock.advance(600L);
		List<CrabSpecies> caught = logic.onInventoryChanged(2, 0, 0);
		check(caught.equals(List.of(CrabSpecies.RED)), "red caught");
		check(logic.sessionCount(CrabSpecies.RED) == 1L, "red session count");
		check(logic.lifetimeCount(CrabSpecies.RED) == 1L, "red lifetime count");
		check(logic.sessionTotal() == 1L, "red session total");
		check(logic.xpGained() == 64L, "red XP");
		check(logic.lastCaught() == CrabSpecies.RED, "red last caught");
		check(logic.pendingCount() == 0, "pending consumed");
	}

	private static void blueCatchFromPerLocationTrap()
	{
		FakeClock clock = new FakeClock(2_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 3, 0);
		check(logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58889), "blue click accepted");
		clock.advance(750L);
		List<CrabSpecies> caught = logic.onInventoryChanged(0, 5, 0);
		check(caught.equals(List.of(CrabSpecies.BLUE)), "blue caught");
		check(logic.sessionCount(CrabSpecies.BLUE) == 1L, "blue session count");
		check(logic.xpGained() == 136L, "blue XP");
	}

	private static void rainbowCatchFromFullTrap()
	{
		FakeClock clock = new FakeClock(3_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		check(logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58911), "rainbow click accepted");
		clock.advance(500L);
		List<CrabSpecies> caught = logic.onInventoryChanged(0, 0, 1);
		check(caught.equals(List.of(CrabSpecies.RAINBOW)), "rainbow caught");
		check(logic.xpGained() == 216L, "rainbow XP");
	}

	private static void nonCrabInventoryChangesIgnored()
	{
		FakeClock clock = new FakeClock(4_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		check(logic.onInventoryChanged(5, 5, 5).isEmpty(), "no pending no catch");
		clock.advance(100L);
		// A real catch after the ignored withdrawal is still counted using the new baseline.
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908);
		clock.advance(500L);
		check(logic.onInventoryChanged(6, 5, 5).equals(List.of(CrabSpecies.RED)), "catch after ignored change");
		check(logic.sessionTotal() == 1L, "only real catch counted");
	}

	private static void pendingExpires()
	{
		FakeClock clock = new FakeClock(5_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58909);
		clock.advance(5_001L);
		check(logic.onInventoryChanged(0, 1, 0).isEmpty(), "expired pending ignored");
		check(logic.sessionTotal() == 0L, "expired pending no count");
		check(logic.pendingCount() == 0, "expired pending pruned");
	}

	private static void unknownTrapFallsBackToInventorySpecies()
	{
		FakeClock clock = new FakeClock(6_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		check(logic.onMenuOptionClicked("Empty", "<col=ff9040>Crab trap (full)</col>", 0), "unknown id click accepted");
		clock.advance(300L);
		check(logic.onInventoryChanged(0, 1, 0).equals(List.of(CrabSpecies.BLUE)), "fallback credits actual item");
	}

	private static void duplicateClickIsDeduplicated()
	{
		FakeClock clock = new FakeClock(7_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		check(logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908), "first click accepted");
		clock.advance(100L);
		check(logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908), "duplicate click accepted but ignored");
		check(logic.pendingCount() == 1, "duplicate click not queued twice");
		clock.advance(500L);
		check(logic.onInventoryChanged(1, 0, 0).equals(List.of(CrabSpecies.RED)), "duplicate click one catch");
		check(logic.onInventoryChanged(2, 0, 0).isEmpty(), "second crab not double counted");
	}

	private static void sharedFullTrapIdDifferentLocationsNotDeduplicated()
	{
		FakeClock clock = new FakeClock(7_500_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		// Full Red crab traps all share object ID 58908; two different traps clicked rapidly must
		// each keep their own pending catch.
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908, locationKey(100, 200));
		clock.advance(120L);
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908, locationKey(101, 200));
		check(logic.pendingCount() == 2, "different trap locations both queued");
		clock.advance(600L);
		List<CrabSpecies> caught = logic.onInventoryChanged(2, 0, 0);
		check(caught.size() == 2, "two crabs credited from shared trap id");
		check(logic.sessionTotal() == 2L, "two catches from different red traps");
		check(logic.pendingCount() == 0, "both shared-id pending clicks consumed");
	}

	private static long locationKey(int sceneX, int sceneY)
	{
		return ((long) sceneX << 32) | (sceneY & 0xFFFFFFFFL);
	}

	private static void multiplePendingClicksMatchSeparately()
	{
		FakeClock clock = new FakeClock(8_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908);
		clock.advance(120L);
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58909);
		clock.advance(500L);
		List<CrabSpecies> caught = logic.onInventoryChanged(1, 1, 0);
		check(caught.containsAll(Arrays.asList(CrabSpecies.RED, CrabSpecies.BLUE)) && caught.size() == 2, "both pending credited");
		check(logic.sessionTotal() == 2L, "two total");
		check(logic.pendingCount() == 0, "both pending consumed");
	}

	private static void baselineFirstInventoryChangeIgnored()
	{
		FakeClock clock = new FakeClock(9_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908);
		check(logic.onInventoryChanged(3, 0, 0).isEmpty(), "first inventory change is baseline");
		check(logic.sessionTotal() == 0L, "baseline not counted");
		check(logic.pendingCount() == 1, "pending retained through baseline");
		clock.advance(200L);
		check(logic.onInventoryChanged(3, 0, 0).isEmpty(), "unchanged inventory no catch");
		check(logic.pendingCount() == 1, "pending still waiting");
		clock.advance(200L);
		check(logic.onInventoryChanged(4, 0, 0).equals(List.of(CrabSpecies.RED)), "delta after baseline caught");
	}

	private static void hunterProgressAndCatchesToNextLevel()
	{
		FakeClock clock = new FakeClock(10_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		check(!logic.hunterKnown(), "hunter unknown initially");
		check(logic.xpRemainingToNextLevel() == 0L, "unknown remaining 0");
		check(logic.catchesToNextLevel(CrabSpecies.RED) == 0L, "unknown catches 0");
		check(logic.hunterProgress() == 0.0, "unknown progress 0");

		int level = 50;
		long base = Experience.getXpForLevel(level);
		long next = Experience.getXpForLevel(level + 1);
		long quarter = base + (next - base) / 4;
		logic.updateHunter((int) quarter, level);
		check(logic.hunterKnown(), "hunter known");
		check(logic.hunterLevel() == level, "hunter level");
		check(logic.hunterXp() == quarter, "hunter xp");
		long remaining = next - quarter;
		check(logic.xpRemainingToNextLevel() == remaining, "remaining XP");
		check(logic.catchesToNextLevel(CrabSpecies.RED) == ceilDiv(remaining, 64L), "red catches to next");
		check(logic.catchesToNextLevel(CrabSpecies.BLUE) == ceilDiv(remaining, 136L), "blue catches to next");
		check(logic.catchesToNextLevel(CrabSpecies.RAINBOW) == ceilDiv(remaining, 216L), "rainbow catches to next");
		double expectedProgress = (quarter - base) / (double) (next - base);
		check(Math.abs(logic.hunterProgress() - expectedProgress) < 1e-9, "hunter progress");

		// Invalid level falls back to deriving it from XP.
		logic.updateHunter((int) base, 0);
		check(logic.hunterLevel() == level, "level derived from XP");
	}

	private static void ratesAndTimeToNextLevel()
	{
		FakeClock clock = new FakeClock(20_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		int level = 60;
		long base = Experience.getXpForLevel(level);
		long next = Experience.getXpForLevel(level + 1);
		long xp = base + 1_000L;
		logic.updateHunter((int) xp, level);

		check(logic.catchesPerHour() == 0.0, "no catches rate 0");
		// The session has not started, so there is no XP/hour rate to estimate the ETA from.
		check(logic.timeToNextLevelMs() == -1L, "eta unknown before session");

		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908);
		clock.advance(600L);
		logic.onInventoryChanged(1, 0, 0);
		// While elapsed is under the 1s minimum rate window, rates are 0 and ETA is unknown.
		check(logic.timeToNextLevelMs() == -1L, "eta unknown under rate window");
		clock.advance(36_000L); // elapsed 36s
		check(Math.abs(logic.sessionElapsedMs() - 36_000L) < 1e-6, "elapsed 36s");
		check(Math.abs(logic.catchesPerHour() - 100.0) < 1e-9, "catches per hour");
		check(Math.abs(logic.speciesPerHour(CrabSpecies.RED) - 100.0) < 1e-9, "species per hour");
		check(Math.abs(logic.xpPerHour() - 6_400.0) < 1e-9, "xp per hour");
		long remaining = next - xp;
		long expectedEta = (long) Math.ceil(remaining / 6_400.0 * 3_600_000.0);
		check(logic.timeToNextLevelMs() == expectedEta, "time to next level");
		check(CrabTrackerLogic.perHour(1, 3_600_000) == 1.0, "perHour 1h");
		check(CrabTrackerLogic.perHour(5, 500) == 0.0, "perHour ignores sub-second window");
	}

	private static void maxedHunter()
	{
		FakeClock clock = new FakeClock(30_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.updateHunter(200_000_000, 99);
		check(logic.xpRemainingToNextLevel() == 0L, "max remaining 0");
		check(logic.catchesToNextLevel(CrabSpecies.RED) == 0L, "max catches 0");
		check(logic.timeToNextLevelMs() == 0L, "max eta 0");
		check(logic.hunterProgress() == 1.0, "max progress 1");
	}

	private static void resetSessionKeepsLifetime()
	{
		FakeClock clock = new FakeClock(40_000_000L);
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, clock);
		logic.setLoggedIn(true);
		logic.setInventoryBaseline(0, 0, 0);
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58908);
		clock.advance(1_000L);
		logic.onInventoryChanged(1, 0, 0);
		clock.advance(36_000L);
		check(logic.sessionTotal() == 1L, "session before reset");
		logic.resetSession();
		check(logic.sessionTotal() == 0L, "session reset");
		check(logic.sessionCount(CrabSpecies.RED) == 0L, "species session reset");
		check(logic.xpGained() == 0L, "xp reset");
		check(logic.sessionElapsedMs() == 0L, "timer reset");
		check(logic.catchesPerHour() == 0.0, "rate reset");
		check(logic.lastCaught() == null, "last caught reset");
		check(logic.lifetimeTotal() == 1L, "lifetime preserved");
		// Reset while a click is pending clears the pending queue.
		logic.onMenuOptionClicked("Empty", "Crab trap (full)", 58909);
		logic.resetSession();
		check(logic.pendingCount() == 0, "pending cleared on reset");
	}

	private static void lifetimeLoadAndReset()
	{
		CrabTrackerLogic logic = new CrabTrackerLogic(5_000L, new FakeClock(50_000_000L));
		EnumMap<CrabSpecies, Long> counts = new EnumMap<>(CrabSpecies.class);
		counts.put(CrabSpecies.RED, 12L);
		counts.put(CrabSpecies.BLUE, 34L);
		counts.put(CrabSpecies.RAINBOW, 56L);
		logic.loadLifetime(counts);
		check(logic.lifetimeCount(CrabSpecies.RED) == 12L, "loaded red");
		check(logic.lifetimeTotal() == 102L, "loaded total");
		check(logic.sessionTotal() == 0L, "loaded lifetime not session");
		logic.resetLifetime();
		check(logic.lifetimeTotal() == 0L, "lifetime reset");
		logic.loadLifetime(null);
		check(logic.lifetimeTotal() == 0L, "null lifetime load safe");
	}

	private static void storeRoundTrip() throws Exception
	{
		Path dir = Files.createTempDirectory("crab-tracker-test");
		try
		{
			File file = dir.resolve("crab-tracker.properties").toFile();
			CrabTrackerStore store = new CrabTrackerStore(file);
			check(store.load().get(CrabSpecies.RED) == 0L, "missing file zeros");

			EnumMap<CrabSpecies, Long> counts = new EnumMap<>(CrabSpecies.class);
			counts.put(CrabSpecies.RED, 7L);
			counts.put(CrabSpecies.BLUE, 8L);
			counts.put(CrabSpecies.RAINBOW, 9L);
			store.save(counts);
			EnumMap<CrabSpecies, Long> loaded = store.load();
			check(loaded.get(CrabSpecies.RED) == 7L, "store red roundtrip");
			check(loaded.get(CrabSpecies.BLUE) == 8L, "store blue roundtrip");
			check(loaded.get(CrabSpecies.RAINBOW) == 9L, "store rainbow roundtrip");
			check(!new File(file.getAbsolutePath() + ".tmp").exists(), "temp file moved");

			// Negative and malformed values are sanitised rather than trusted.
			Files.write(file.toPath(), "red=-5\nblue=nope\nrainbow=42\n".getBytes(StandardCharsets.UTF_8));
			EnumMap<CrabSpecies, Long> sanitized = store.load();
			check(sanitized.get(CrabSpecies.RED) == 0L, "negative sanitised");
			check(sanitized.get(CrabSpecies.BLUE) == 0L, "malformed sanitised");
			check(sanitized.get(CrabSpecies.RAINBOW) == 42L, "valid parsed beside malformed");
		}
		finally
		{
			Files.deleteIfExists(dir.resolve("crab-tracker.properties"));
			Files.deleteIfExists(dir);
		}
	}

	private static void formatting()
	{
		check(CrabTrackerPanel.formatEta(1L).equals("1m"), "eta sub-minute");
		check(CrabTrackerPanel.formatEta(60_000L).equals("1m"), "eta 1m");
		check(CrabTrackerPanel.formatEta(3_900_000L).equals("1h 5m"), "eta 1h5m");
		check(CrabTrackerPanel.formatEta(100L * 3_600_000L).equals("99h+"), "eta capped");
		check(CrabTrackerPanel.formatCompact(0L).equals("0"), "compact 0");
		check(CrabTrackerPanel.formatCompact(999L).equals("999"), "compact 999");
		check(CrabTrackerPanel.formatCompact(1_500L).equals("1.5K"), "compact 1.5K");
		check(CrabTrackerPanel.formatCompact(2_000_000L).equals("2M"), "compact 2M");
		check(CrabTrackerPanel.formatCompact(1_260_000_000L).equals("1.3B"), "compact 1.3B");
		check(CrabTrackerPanel.formatNumber(1234567L).equals("1,234,567"), "number grouping");
	}

	private static long ceilDiv(long value, long divisor)
	{
		return (value + divisor - 1L) / divisor;
	}

	private static void check(boolean condition, String label)
	{
		checks++;
		if (!condition)
		{
			throw new AssertionError("FAILED: " + label);
		}
	}

	private static final class FakeClock implements LongSupplier
	{
		private long now;

		FakeClock(long start)
		{
			this.now = start;
		}

		void advance(long millis)
		{
			now += millis;
		}

		@Override
		public long getAsLong()
		{
			return now;
		}
	}
}
