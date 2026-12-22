# Crab Tracker

A standalone RuneLite plugin for **RuneLite Mobile** (and desktop RuneLite) that tracks crab trapping
catches in a sidebar panel.

It supports all three trap-caught crabs:

| Crab | Item IDs | Hunter level | XP per catch | Islands |
| --- | --- | --- | --- | --- |
| Red crab | `31671` | 21 | 64 | The Pandemonium |
| Blue crab | `31674` | 48 | 136 | The Great Conch |
| Rainbow crab | `31677`, `31680`, `31683` | 77 | 216 | The Crown Jewel |

The three Rainbow crab item IDs are the colour variants; all three count as Rainbow crabs.

## Sidebar panel

- **Hunter** – live Hunter level, XP progress bar, XP remaining to the next level, estimated time to
  the next level at the current session XP/hour, and the number of catches of each crab species
  needed to reach the next level (at the current Hunter XP). Updates from the in-game Hunter XP.
- **Session** – session time (starts at the first catch), total crabs caught, crabs/hour, XP gained
  (catches × catch XP), XP/hour and the last species caught.
- **Species caught** – per-species session counts and catches/hour.
- **All-time** – persistent total and per-species counts, stored across plugin reloads and game
  restarts in `~/.runelite/crab-tracker.properties` (shared by characters used on that RuneLite
  installation).
- **Reset session** resets session counts, XP and the timer; all-time totals stay.
  **Reset all-time** clears the persisted totals after confirmation.

Time to next level and per-species catches to next level are estimates based on the session's
current XP/hour and the listed catch XP values; they show `—` until there is a catch rate.

## How catches are detected

1. The player clicks **Empty** on a **Crab trap (full)**. Both the shared full-trap object IDs
   (`58908`–`58912`) and the per-location trap objects (`58884`–`58903`) are recognised, so it works
   whether the client reports the base location object or the full-trap morph.
2. The plugin opens a short (5 second) pending window for that trap click.
3. When a Red, Blue or Rainbow crab appears in the inventory within that window, one pending click
   is consumed and one catch is credited for that species.

Inventory changes outside a pending full-trap click (bank withdrawals, looting, picking up dropped
crabs, cooking/cutting crabs, etc.) are ignored. If the full-trap object ID identifies the species,
that species is credited; otherwise the actual crab item that appeared is used. Duplicate clicks on
the same trap location within 350 ms are de-duplicated; two different traps sharing a full-trap
object ID are tracked separately.

The plugin resets its inventory baseline on login and clears pending clicks on logout/hop; catches
are counted only from inventory deltas while logged in. XP gained is derived from the fixed catch XP
values (Guild Hunter outfit and anti-odour salt do not affect crab trapping).

## Build

```sh
./build.sh
# against a specific client jar:
RL=/path/to/runelite.jar ./build.sh
```

The default classpath is the RuneLite jar installed by RuneLite Mobile:

`/proc/1/root/storage/emulated/0/Android/data/com.codyedwin.runelitemobile.debug/files/runelite/runelite.jar`

The output jar is `crabtracker.jar` (Java 11 bytecode, no dependencies beyond the RuneLite jar).

## Test

```sh
./test.sh
# or against a specific client jar:
RL=/path/to/runelite.jar ./test.sh
```

`test.sh` compiles the plugin and the dependency-free `CrabTrackerLogicTest` (136 checks covering
species/item/trap mapping, menu matching, pending/catch accounting, expiry, de-duplication, Hunter
level/XP math, catches and time to next level, rates, resets, persistence and formatting).

## Load

Copy `crabtracker.jar` to `/sdcard/RuneLite/plugins/` on the device (or the app's plugin folder).
RuneLite Mobile hot-reloads jars from there while running; otherwise it loads on the next PLAY.
The plugin is also published through the RuneLite Mobile `custom-plugins` release so the plugin
updater can download it.

On desktop RuneLite, put the jar on the classpath/plugin folder and enable **Crab Tracker** in the
plugin list.

## Compatibility notes

- Java 11 source level, RuneLite 1.13.9 API, `enabledByDefault = true`.
- No `@Subscribe`: events are registered by hand in `startUp` and unregistered in `shutDown`, so the
  jar hot-loads on RuneLite Mobile's JVM.
- Does not use `net.runelite.api.gameval.*` or other post-1.13.9 additions.
- Client API reads happen on the client thread; Swing updates happen on the EDT; lifetime file
  writes happen on a small background executor.
- All-time totals are installation-wide (`~/.runelite/crab-tracker.properties`), not per character.

## Layout

```
src/net/runelite/client/plugins/crabtracker/
  CrabTrackerPlugin.java   plugin lifecycle, EventBus wiring, client-thread sync, nav icon
  CrabTrackerLogic.java    pure session/lifetime accounting, pending clicks, XP/ETA math
  CrabSpecies.java         crab items, XP/levels, trap object IDs, menu matching
  CrabTrackerStore.java    atomic persistence of all-time totals
  CrabTrackerPanel.java    sidebar UI (Hunter, session, species, all-time, reset buttons)
  CrabTrackerTheme.java    dark RuneLite palette
  CrabTrackerFonts.java    font helper
  RoundedPanel.java, FlatButton.java, CrabProgressBar.java, StatusPill.java, SpeciesDot.java
tests/.../CrabTrackerLogicTest.java   dependency-free logic checks
build.sh, test.sh
```

## Data attribution

Catch XP, Hunter levels, crab item IDs and crab-trapping mechanics are from the
[Old School RuneScape Wiki](https://oldschool.runescape.wiki/w/Crab_trapping) (CC BY-NC-SA 3.0).
Trap object and varbit mappings are from RuneLite 1.13.9's `HunterPlugin` / gameval data.
RuneLite is BSD-2-Clause licensed. Old School RuneScape is a trademark of Jagex Ltd.
