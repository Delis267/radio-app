#!/usr/bin/env bash
# Misst die Testabdeckung je Testart (ADR 006) und zeigt sie als Übersicht nach Bereichen und Paketen.
# Läuft unter macOS, Linux und Windows (Git Bash), Dauer etwa zwei Minuten.
#
#   bash scripts/testabdeckung.sh
#
# Den End-to-End-Test misst das Skript nicht selbst, er braucht Emulator und Konten.
# Die Übersicht nimmt den letzten Lauf von "bash e2e/happy-path.sh --abdeckung", falls es einen gibt.
# Ergebnis: app/build/reports/coverage/overview/index.html, dazu abdeckung.svg für den Bericht.
set -euo pipefail
cd "$(dirname "$0")/.."

# Das JDK von Android Studio passt für Gradle, ein gesetztes JAVA_HOME ist oft zu alt
for jbr in "/c/Program Files/Android/Android Studio/jbr" "/Applications/Android Studio.app/Contents/jbr/Contents/Home"; do
  if [ -d "$jbr" ]; then export JAVA_HOME="$jbr"; fi
done

data=app/build/coverage-data
rm -rf "$data"
mkdir -p "$data"

# Je Testart ein eigener Lauf, sonst lässt sich die Abdeckung nicht trennen. Testfilter nach Paketen aus ADR 006
measure() {
  local name=$1
  shift
  echo "Messe $name …"
  sh ./gradlew testDebugUnitTest "$@" -q
  cp app/build/outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec "$data/$name.exec"
  # Anzahl der ausgeführten Tests aus den Ergebnissen
  cat app/build/test-results/testDebugUnitTest/*.xml | sed -n 's/.*<testsuite [^>]* tests="\([0-9]*\)".*/\1/p' |
    awk '{s += $1} END {print s}' > "$data/$name.count"
}
measure unit --tests 'com.iu.radio_app.data.*' --tests 'com.iu.radio_app.model.*' --tests 'com.iu.radio_app.ui.*'
measure usecase --tests 'com.iu.radio_app.usecase.*'
measure arch --tests 'com.iu.radio_app.ArchitekturTest'
rm "$data/arch.exec"

sh ./gradlew coverageOverview -q
echo
echo "Übersicht: app/build/reports/coverage/overview/index.html"
