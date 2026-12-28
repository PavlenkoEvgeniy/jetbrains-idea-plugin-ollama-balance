#!/usr/bin/env bash
# Compiles and tests the pure-Java parts against an already installed JetBrains
# IDE, without asking Gradle to download the IntelliJ Platform.
#
# Required environment:
#   PLATFORM_HOME  path to an installed JetBrains IDE (its lib/ has platform jars)
#   JUNIT_JAR      path to a JUnit 4 jar (with hamcrest)
# Optional:
#   JBR_HOME       JDK home; defaults to $PLATFORM_HOME/jbr, then `java` on PATH
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PLATFORM_HOME="${PLATFORM_HOME:?set PLATFORM_HOME to an installed JetBrains IDE}"
JUNIT_JAR="${JUNIT_JAR:?set JUNIT_JAR to a JUnit 4 jar}"
JBR_HOME="${JBR_HOME:-$PLATFORM_HOME/jbr}"

if [ ! -x "$JBR_HOME/bin/javac" ]; then
  echo "javac not found in $JBR_HOME/bin; set JBR_HOME to a JDK 17+" >&2
  exit 1
fi

OUT="${TMPDIR:-/tmp}/ollama-balance-build"
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/test-classes"

cd "$ROOT"
"$JBR_HOME/bin/javac" --release 17 -cp "$PLATFORM_HOME/lib/*" -d "$OUT/classes" \
  $(find src/main/java -name '*.java')
"$JBR_HOME/bin/javac" --release 17 -cp "$OUT/classes:$JUNIT_JAR" -d "$OUT/test-classes" \
  $(find src/test/java -name '*.java')

TESTS=(
  dev.pavlenkoevgeniy.ollamabalance.core.FormatTest
  dev.pavlenkoevgeniy.ollamabalance.core.HttpLayerTest
  dev.pavlenkoevgeniy.ollamabalance.core.JsonTest
  dev.pavlenkoevgeniy.ollamabalance.core.OllamaApiTest
  dev.pavlenkoevgeniy.ollamabalance.core.PollingPolicyTest
  dev.pavlenkoevgeniy.ollamabalance.core.QuotaParserTest
  dev.pavlenkoevgeniy.ollamabalance.core.SpendParserTest
  dev.pavlenkoevgeniy.ollamabalance.core.StatusRendererTest
)
"$JBR_HOME/bin/java" -cp "$OUT/classes:$OUT/test-classes:$JUNIT_JAR" org.junit.runner.JUnitCore "${TESTS[@]}"
