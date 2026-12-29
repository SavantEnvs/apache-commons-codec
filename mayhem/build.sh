#!/usr/bin/env bash
# Build commons-codec with Maven (offline once the repository in $M2_REPO is populated), compile the Jazzer
# harnesses in mayhem/*Fuzzer.java and write one launcher per harness to /mayhem/target/fuzz/<Harness>.
set -euo pipefail
SRC="${SRC:-/mayhem}"
cd "$SRC"
: "${JAVA_HOME:=/opt/toolchains/java/jdk}"
: "${M2_REPO:=/opt/toolchains/java/m2}"
: "${JAZZER_HOME:=/opt/toolchains/deps/jazzer-0.30.0}"
# Java has no native code to sanitize: SANITIZER_FLAGS (the base's ASan/UBSan set) is accepted so the build contract's
# knob exists, but nothing here consumes it; Jazzer's own bug detectors (and JVM exceptions) are the sanitizers.
# DEBUG_FLAGS (DWARF <= 3) is for the native launcher; the Java harness classes are compiled with javac -g.
: "${SANITIZER_FLAGS=}"
: "${DEBUG_FLAGS:=-g -gdwarf-3}"
: "${CC:=clang}"
export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"

MVN=(mvn -B -q -Dmaven.repo.local="$M2_REPO")
# First (online) build populates the repository; later runs, including the air-gapped PATCH re-run, resolve from it.
[ -f "$M2_REPO/.populated" ] && MVN+=(-o)
SKIPS=(-Drat.skip=true -Dcheckstyle.skip=true -Dclirr.skip=true -Djapicmp.skip=true -Danimal.sniffer.skip=true
       -Dmaven.javadoc.skip=true -Djacoco.skip=true -Dpmd.skip=true -Dspotbugs.skip=true)

"${MVN[@]}" "${SKIPS[@]}" -DskipTests package
# The test suite is compiled and the surefire provider + test dependencies cached now (one quick test run), so test.sh only has to run it.
"${MVN[@]}" "${SKIPS[@]}" -Dtest=HexTest -Dsurefire.failIfNoSpecifiedTests=false test
touch "$M2_REPO/.populated"

JAR=$(ls target/commons-codec-*.jar | grep -v -e sources -e javadoc -e tests | head -n1)
OUT="$SRC/target/fuzz"
mkdir -p "$OUT/classes"
API="$JAZZER_HOME/lib/jazzer_standalone.jar"
# -g plus the project jar: Jazzer instruments the project classes at load time (--instrumentation_includes).
javac -g -cp "$SRC/$JAR:$API" -d "$OUT/classes" "$SRC"/mayhem/*Fuzzer.java

# Mayhem needs a native (ELF) target: ship the Jazzer launcher next to the harness classes; the Mayhemfiles
# call it as `jazzer --cp=... --target_class=<Harness>`.
cp "$JAZZER_HOME/bin/jazzer" "$OUT/jazzer"
cp "$API" "$OUT/jazzer_standalone.jar"
chmod 755 "$OUT/jazzer"

# One native launcher per harness: /mayhem/target/fuzz/<Harness> (the Mayhemfile targets).
for src in "$SRC"/mayhem/*Fuzzer.java; do
  name=$(basename "$src" .java)
  # shellcheck disable=SC2086
  $CC $SANITIZER_FLAGS $DEBUG_FLAGS -DHARNESS="$name" -DJAR="$SRC/$JAR" -DDIR="$OUT" -DJDK="$JAVA_HOME" \
    "$SRC/mayhem/launcher.c" -o "$OUT/$name"
done
