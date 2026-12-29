#!/usr/bin/env bash
#
# mayhem/test.sh — RUN this repo's OWN functional test suite (already built by mayhem/build.sh).
# exit 0 = pass. EDIT per repo. PATCH-grade oracle: after an agent patches the source, the grader
# rebuilds (build.sh) then runs this. DELETE this file if the repo has no meaningful tests.
#
# IMPORTANT:
#  * Must assert BEHAVIOR/OUTPUT, not just exit status. The oracle has to check asserted values /
#    golden-output diffs / known-answer results — so a PATCH that "fixes" a bug by making the program
#    exit(0) (or any no-op) FAILS here. Running inputs and checking only "exit 0 / didn't crash" is
#    NOT a functional test (it's trivially reward-hackable) — use the project's real assertion suite.
#  * Do NOT build here — mayhem/build.sh already compiled the test suite (with the project's normal
#    flags). This script only RUNS the pre-built tests and reports counts. If the test runner is
#    missing, that's a build.sh bug — fail loudly rather than silently rebuilding.
#  * REQUIRED OUTPUT — a CTRF (https://ctrf.io) summary so Mayhem/the PATCH grader reads the counts:
#      - writes a CTRF JSON report to ${CTRF_REPORT:-$SRC/ctrf-report.json}, and
#      - prints a one-line `CTRF {...}` marker to stdout (same JSON, compact).
#    Only `results.summary` (with tests/passed/failed/pending/skipped/other) is required.
#    Use the emit_ctrf helper below; it computes tests = passed+failed+skipped and sets the exit
#    code (0 iff failed==0). Map your framework's output to passed/failed/skipped.
set -uo pipefail
[ -n "${SOURCE_DATE_EPOCH:-}" ] || unset SOURCE_DATE_EPOCH
: "${MAYHEM_JOBS:=$(nproc)}"   # build parallelism; env-overridable, falls back to nproc (use -j"$MAYHEM_JOBS")
cd "$SRC"
: "${JAVA_HOME:=/opt/toolchains/java/jdk}"
: "${M2_REPO:=/opt/toolchains/java/m2}"
export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"

# emit_ctrf <tool> <passed> <failed> [skipped] [pending] [other]
# Writes a CTRF report (file + stdout `CTRF {...}` marker) and returns non-zero iff failed>0.
emit_ctrf() {
  local tool="$1" passed="$2" failed="$3" skipped="${4:-0}" pending="${5:-0}" other="${6:-0}"
  local tests=$(( passed + failed + skipped + pending + other ))
  cat > "${CTRF_REPORT:-$SRC/ctrf-report.json}" <<JSON
{
  "results": {
    "tool": { "name": "$tool" },
    "summary": {
      "tests": $tests,
      "passed": $passed,
      "failed": $failed,
      "pending": $pending,
      "skipped": $skipped,
      "other": $other
    }
  }
}
JSON
  printf 'CTRF {"results":{"tool":{"name":"%s"},"summary":{"tests":%d,"passed":%d,"failed":%d,"pending":%d,"skipped":%d,"other":%d}}}\n' \
    "$tool" "$tests" "$passed" "$failed" "$pending" "$skipped" "$other"
  [ "$failed" -eq 0 ]
}

# RUN upstream's own JUnit known-answer tests (compiled by build.sh; dependencies are in $M2_REPO, so this is
# offline). Counts come from the surefire XML reports, so a program that no longer runs yields no reports
# and fails here.
TESTS='Base64Test,Base32Test,Base16Test,HexTest,BinaryCodecTest,Blake3Test,DigestUtilsTest,HmacUtilsTest,Md5CryptTest,Sha2CryptTest,UnixCryptTest,SoundexTest,MetaphoneTest,URLCodecTest,QCodecTest,BCodecTest,QuotedPrintableCodecTest,PureJavaCrc32Test,MurmurHash3Test,DigestTest'
rm -rf target/surefire-reports
mvn -B -q -o -Dmaven.repo.local="$M2_REPO" -Drat.skip=true -Dcheckstyle.skip=true -Dclirr.skip=true \
  -Djapicmp.skip=true -Danimal.sniffer.skip=true -Djacoco.skip=true -Dpmd.skip=true -Dspotbugs.skip=true \
  -Dsurefire.failIfNoSpecifiedTests=false -Dtest="$TESTS" test > /tmp/mvn-test.log 2>&1
rc=$?
tail -n 30 /tmp/mvn-test.log
shopt -s nullglob
reports=(target/surefire-reports/TEST-*.xml)
if [ "${#reports[@]}" -eq 0 ]; then
  echo "no surefire reports: the test run did not execute" >&2
  emit_ctrf "maven-surefire" 0 1 0
  exit 1
fi
read -r total fail err skip < <(python3 - "${reports[@]}" <<'PY'
import sys, xml.etree.ElementTree as ET
t = f = e = s = 0
for p in sys.argv[1:]:
    r = ET.parse(p).getroot()
    t += int(r.get("tests", 0)); f += int(r.get("failures", 0)); e += int(r.get("errors", 0)); s += int(r.get("skipped", 0))
print(t, f, e, s)
PY
)
failed=$(( fail + err ))
passed=$(( total - failed - skip ))
[ "$rc" -eq 0 ] || [ "$failed" -gt 0 ] || failed=1
emit_ctrf "maven-surefire" "$passed" "$failed" "$skip"
