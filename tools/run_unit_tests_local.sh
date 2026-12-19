#!/usr/bin/env bash
# Compiles and runs the pure-JVM unit tests (domain logic) WITHOUT the Android SDK,
# using the Kotlin compiler bundled with Gradle. Room annotations are stubbed.
# Usage: tools/run_unit_tests_local.sh [gradle-lib-dir]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
L="${1:-$(ls -d /opt/gradle*/lib 2>/dev/null | head -1)}"
[ -d "$L" ] || { echo "Gradle lib dir not found; pass it as arg 1"; exit 2; }
OUT="$(mktemp -d)"; trap 'rm -rf "$OUT"' EXIT
mkdir -p "$OUT/stubs/androidx/room" "$OUT/classes"
cat > "$OUT/stubs/androidx/room/Stubs.kt" <<'K'
package androidx.room
annotation class Entity(val tableName: String = "")
annotation class PrimaryKey(val autoGenerate: Boolean = false)
K
KCP="$(ls $L/kotlin-compiler-embeddable-*.jar $L/kotlin-stdlib-2*.jar $L/kotlin-reflect-*.jar $L/kotlin-script-runtime-*.jar $L/kotlin-daemon-embeddable-*.jar $L/trove4j*.jar $L/annotations-*.jar $L/kotlinx-coroutines-core-jvm*.jar | tr '\n' ':')"
STD="$(ls $L/kotlin-stdlib-2*.jar | head -1)"
JUNIT="$(ls $L/junit-4*.jar | head -1):$(ls $L/hamcrest-core-*.jar | head -1)"
M="$ROOT/app/src/main/java/com/wordnest/dailyvocabulary"
java -cp "$KCP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect \
  -cp "$STD:$JUNIT" -d "$OUT/classes" \
  "$OUT/stubs/androidx/room/Stubs.kt" "$M/domain" \
  "$M/data/local/entity/WordEntity.kt" "$M/data/local/entity/UserWordProgressEntity.kt" \
  "$M/data/prefs/EnglishLevel.kt" \
  "$ROOT/app/src/test" 2>&1 | grep -v "^Picked up" || true
CLASSES=$(cd "$OUT/classes" && find . -name '*Test.class' | sed 's#^\./##; s#\.class$##; s#/#.#g' | tr '\n' ' ')
java -cp "$OUT/classes:$STD:$JUNIT" org.junit.runner.JUnitCore $CLASSES 2>&1 | grep -v "^Picked up"
