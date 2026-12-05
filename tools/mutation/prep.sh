#!/bin/bash
# Copies core's sources to the work copy and compiles them once, as the base for fast.sh.
# Run from the repository root, after every change to core and before run.sh.
. "$(dirname "$0")/common.sh"
rm -rf "$WORK/dump-phone/core/src" "$WORK/base" "$WORK/over" "$WORK/dump-phone/target/mutation-workers"
mkdir -p "$WORK/dump-phone/core"
cp -r core/src "$WORK/dump-phone/core/src"
cp settings.gradle build.gradle "$WORK/dump-phone/"
cp core/build.gradle "$WORK/dump-phone/core/"
# the hyphenation test reads the French patterns from the reader's assets
mkdir -p "$WORK/dump-phone/sumiflow/src/main/assets/sumiflow"
cp -r sumiflow/src/main/assets/sumiflow/hyph "$WORK/dump-phone/sumiflow/src/main/assets/sumiflow/"
cd "$WORK/dump-phone" && find core/src/main/java core/src/test/java -name '*.java' > "$WORK/base-src.txt"
"${JAVA_BIN}javac" -nowarn -encoding UTF-8 -proc:none -d "$WORK/base" -cp "$CP" @"$WORK/base-src.txt"
