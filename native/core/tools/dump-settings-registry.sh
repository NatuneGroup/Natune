#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Dump the persisted preference registry from the compiled Kotlin oracle to JSON.
#
# This never compiles or edits Kotlin. It reads the class files Gradle already
# produced for shared-domain, so the existing implementation stays the oracle.
# Build those classes first:
#
#   ./gradlew -Pnatune.androidSdk=false :shared-domain:classes
#
# Then run this. It needs a JDK 21 (for jshell) and the Kotlin stdlib jar that
# Gradle already resolved into its cache.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
CLASSES="$ROOT/shared-domain/build/classes/kotlin/jvm/main"
OUT="${1:-$ROOT/native/core/fixtures/settings-registry.json}"

if [ ! -d "$CLASSES" ]; then
    echo "missing $CLASSES; run ./gradlew -Pnatune.androidSdk=false :shared-domain:classes" >&2
    exit 1
fi

JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
JSHELL="$JAVA_HOME/bin/jshell"
if [ ! -x "$JSHELL" ]; then
    echo "no jshell at $JSHELL; set JAVA_HOME to a JDK 21" >&2
    exit 1
fi

STDLIB="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}"/caches/modules-2 \
    -name 'kotlin-stdlib-*.jar' ! -name '*sources*' 2>/dev/null | sort | tail -1)"
if [ -z "$STDLIB" ]; then
    echo "no kotlin-stdlib jar in the Gradle cache; run a Gradle build first" >&2
    exit 1
fi

# Do not pass --execution local: it drops --class-path from the snippet loader
# and the oracle classes fail to resolve.
"$JSHELL" --class-path "$CLASSES:$STDLIB" --feedback silent \
    "$ROOT/native/core/tools/dump-settings-registry.jsh" >"$OUT"

COUNT="$(grep -c '"name"' "$OUT" || true)"
echo "wrote $COUNT keys to $OUT"