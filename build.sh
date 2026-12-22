#!/bin/sh
# Build the hot-loadable Crab Tracker plugin jar.
#
# Defaults to the RuneLite jar installed by RuneLite Mobile. Override RL to build against another
# copy, e.g. RL=/home/me/.runelite/runelite.jar ./build.sh
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
RL="${RL:-/proc/1/root/storage/emulated/0/Android/data/com.codyedwin.runelitemobile.debug/files/runelite/runelite.jar}"
JAVAC="${JAVAC:-/usr/lib/jvm/java-21-openjdk-arm64/bin/javac}"
JAR="${JAR:-/usr/lib/jvm/java-21-openjdk-arm64/bin/jar}"
OUT="$(mktemp -d)"
"$JAVAC" --release 11 -nowarn -cp "$RL" -d "$OUT" $(find "$HERE/src" -name '*.java')
[ -d "$HERE/resources" ] && cp -R "$HERE/resources/." "$OUT/"
"$JAR" cf "$HERE/crabtracker.jar" -C "$OUT" .
rm -rf "$OUT"
echo "Built $HERE/crabtracker.jar"
