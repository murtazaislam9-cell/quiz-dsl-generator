#!/usr/bin/env bash
# Builds quiz-generator.jar — a self-contained runnable jar.
# Requirements: JDK 17+ (javac / jar on PATH), or ecj.jar next to this script.
set -euo pipefail

cd "$(dirname "$0")"

GSON=lib/gson-2.10.1.jar
OUT=out
JAR_BUILD=jar-build
JAR=quiz-generator.jar

rm -rf "$OUT" "$JAR_BUILD"
mkdir -p "$OUT"

echo ">> Compiling sources..."
ECJ="${ECJ:-ecj.jar}"
if command -v javac >/dev/null 2>&1; then
    javac -encoding UTF-8 -cp "$GSON" -d "$OUT" $(find src -name '*.java')
else
    java -jar "$ECJ" -17 -encoding UTF-8 -cp "$GSON" -d "$OUT" $(find src -name '*.java')
fi

echo ">> Packaging $JAR..."
mkdir -p "$JAR_BUILD"
cp -r "$OUT"/* "$JAR_BUILD"/
# unpack gson (dependency) into the jar, keeping only its classes
cd "$JAR_BUILD"
unzip -oq ../"$GSON" 'com/*' || true
printf 'Manifest-Version: 1.0\nMain-Class: ru.quizgen.Main\n' > MANIFEST.MF
mkdir -p META-INF
mv MANIFEST.MF META-INF/MANIFEST.MF
zip -qr0 ../"$JAR" .
cd ..

rm -rf "$JAR_BUILD" || true
echo ">> Done: $JAR"
echo
echo "Run it:  java -jar $JAR examples/quiz.dsl quiz.html"
