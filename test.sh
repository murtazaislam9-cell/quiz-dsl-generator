#!/usr/bin/env bash
# Compiles the project together with the tests and runs them.
set -euo pipefail
cd "$(dirname "$0")"

GSON=lib/gson-2.10.1.jar
OUT=out-test

rm -rf "$OUT"
mkdir -p "$OUT"

ECJ="${ECJ:-ecj.jar}"
if command -v javac >/dev/null 2>&1; then
    javac -encoding UTF-8 -cp "$GSON" -d "$OUT" $(find src test -name '*.java')
else
    java -jar "$ECJ" -17 -encoding UTF-8 -cp "$GSON" -d "$OUT" $(find src test -name '*.java')
fi

java -cp "$OUT:$GSON" ru.quizgen.DslParserTest
echo
java -cp "$OUT:$GSON" ru.quizgen.HtmlGeneratorTest
