#!/bin/bash
# Test command for mutator, a few seconds a mutant: compiles only one package of core (main and tests) against
# the classes prep.sh built, then runs that package's JUnit tests; a mutant that loops is stopped after 30 s.
# $1: package under ch.dumbphone.core (dict, reader...). Exit 0 only when every test passes.
. "$(dirname "$0")/common.sh"
O="$WORK/over/$(pwd | md5sum | cut -c1-8)"
rm -rf "$O"; mkdir -p "$O"
find core/src/main/java/ch/dumbphone/core/$1 core/src/test/java/ch/dumbphone/core/$1 -name '*.java' > "$O/src.txt"
"${JAVA_BIN}javac" -nowarn -encoding UTF-8 -proc:none -d "$O/classes" -cp "$WORK/base$SEP$CP" @"$O/src.txt" > "$O/javac.log" 2>&1 || exit 1
classes=$(cd core/src/test/java && find ch/dumbphone/core/$1 -name '*Test.java' | sed 's/\.java$//; s#/#.#g')
cd core && timeout 30 "${JAVA_BIN}java" -XX:TieredStopAtLevel=1 -cp "$O/classes$SEP$WORK/base$SEP$CP" org.junit.runner.JUnitCore $classes > "$O/junit.log" 2>&1
