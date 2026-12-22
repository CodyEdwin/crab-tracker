#!/bin/sh
# Compile the plugin plus the dependency-free logic tests and run them.
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
RL="${RL:-/proc/1/root/storage/emulated/0/Android/data/com.codyedwin.runelitemobile.debug/files/runelite/runelite.jar}"
JAVAC="${JAVAC:-/usr/lib/jvm/java-21-openjdk-arm64/bin/javac}"
JAVA="${JAVA:-/usr/lib/jvm/java-21-openjdk-arm64/bin/java}"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
"$JAVAC" --release 11 -nowarn -cp "$RL" -d "$OUT" \
  $(find "$HERE/src" "$HERE/tests" -name '*.java')
"$JAVA" -cp "$OUT:$RL" net.runelite.client.plugins.crabtracker.CrabTrackerLogicTest
