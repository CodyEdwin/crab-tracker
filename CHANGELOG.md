# Changelog

All notable changes to Crab Tracker are documented here.

## 1.0.1 — 2026-12-22

### Fixed

- Duplicate-click suppression is scoped to the clicked trap's scene location, so two different
  traps that share a full-trap object ID (for example two full Red traps both reporting `58908`)
  clicked within 350 ms are each counted instead of the second being merged into the first.

## 1.0.0 — 2026-12-22

### Added

- Sidebar **Crab Tracker** panel with Hunter level, XP progress bar, XP to next level, estimated
  time to next level and per-species catches to next level.
- Session tracking: total crabs caught, per-species counts and rates, catches/hour, XP gained and
  XP/hour, session timer, last catch and reset button.
- Durable all-time Red/Blue/Rainbow totals in `~/.runelite/crab-tracker.properties` with reset.
- Detect catches from **Empty** clicks on full crab traps (shared full-trap object IDs and
  per-location trap objects) confirmed by inventory deltas; bank/other inventory changes ignored.
- Support for Red crab (`31671`), Blue crab (`31674`) and Rainbow crab variants (`31677`, `31680`,
  `31683`) with 64 / 136 / 216 XP per catch.
- Dependency-free logic test suite (132 checks) and `build.sh` against the RuneLite Mobile jar.
- Hot-load safe RuneLite Mobile plugin: manual `EventBus` registrations, no `@Subscribe`, Java 11
  bytecode.
