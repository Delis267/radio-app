#!/usr/bin/env bash
# Startet den E2E-Happy-Path (ADR 006) auf dem Emulator und zeigt dabei die Bedienung der App.
# Läuft kein Emulator, startet das Skript einen, in einem eigenen Fenster. Welchen, legt E2E_AVD fest, sonst der erste.
# Läuft unter macOS, Linux und Windows (Git Bash).
#
#   bash e2e/happy-path.sh               immer gegen das echte Firebase, ohne Stubs
#   bash e2e/happy-path.sh --abdeckung   misst zusätzlich, welche Codezeilen der Test ausführt (JaCoCo)
#
# Konten: stehen in e2e/konten.env (nicht eingecheckt, jede Person legt sie selbst an), was fehlt, wird abgefragt.
# Drei Zeilen ohne Anführungszeichen: HOERER_EMAIL=…, HOERER_PASSWORT=…, MODERATION_PASSWORT=… (für Elise und Tom dasselbe)
# Die Hörerin braucht ein eigenes Testkonto, das Elise und Tom noch nicht bewertet hat. Die Testbewertung wird am Ende gelöscht.
# Ergebnis: Video, Screenshots und alle Einzelschritte (ablauf.log) in build/e2e, je Lauf ein Ordner.
# Maestro: https://docs.maestro.dev, entweder im PATH oder unter ~/maestro-cli bzw. ~/.maestro.
set -euo pipefail
cd "$(dirname "$0")/.."

coverage=false
for option in "$@"; do
  case "$option" in
    --abdeckung) coverage=true ;;
    *) echo "Unbekannte Option: $option (möglich ist nur --abdeckung)" >&2; exit 2 ;;
  esac
done

# Das JDK von Android Studio passt für Gradle und Maestro, ein gesetztes JAVA_HOME ist oft zu alt
for jbr in "/c/Program Files/Android/Android Studio/jbr" "/Applications/Android Studio.app/Contents/jbr/Contents/Home"; do
  if [ -d "$jbr" ]; then export JAVA_HOME="$jbr"; fi
done

maestro=""
for candidate in "$(command -v maestro || true)" "$HOME/maestro-cli/maestro/bin/maestro" "$HOME/.maestro/bin/maestro"; do
  if [ -z "$maestro" ] && [ -n "$candidate" ] && [ -f "$candidate" ]; then maestro="$candidate"; fi
done
if [ -z "$maestro" ]; then
  echo "Maestro nicht gefunden, Anleitung: https://docs.maestro.dev" >&2
  exit 1
fi

# Android SDK: zuerst aus local.properties wie bei Gradle, sonst die üblichen Orte
sdk=$(sed -n 's/^sdk\.dir=//p' local.properties 2>/dev/null | tr -d '\r' | sed 's/\\:/:/g; s/\\\\/\//g')
if [ -n "$sdk" ] && command -v cygpath > /dev/null; then sdk=$(cygpath -u "$sdk"); fi
for candidate in "$sdk" "${ANDROID_HOME:-}" "${LOCALAPPDATA:-}/Android/Sdk" "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do
  if [ -n "$candidate" ] && [ -d "$candidate/platform-tools" ]; then sdk="$candidate"; break; fi
done
adb="$sdk/platform-tools/adb"
if [ ! -d "$sdk/platform-tools" ]; then
  echo "Android SDK nicht gefunden. Android Studio einmal öffnen oder sdk.dir in local.properties setzen." >&2
  exit 1
fi

# Läuft kein Gerät, jetzt schon einen Emulator starten: Er bootet, während die Konten abgefragt werden
started_emulator=false
if ! "$adb" devices | grep -qE $'\tdevice$'; then
  avd="${E2E_AVD:-$("$sdk/emulator/emulator" -list-avds 2>/dev/null | tr -d '\r' | grep -v '^INFO' | head -n 1)}"
  if [ -z "$avd" ]; then
    echo "Kein Emulator gefunden. In Android Studio unter Device Manager einen anlegen." >&2
    exit 1
  fi
  echo "Starte Emulator $avd …"
  # Läuft nach dem Test weiter, damit der nächste Lauf nicht wieder warten muss
  nohup "$sdk/emulator/emulator" -avd "$avd" -no-snapshot-save > /dev/null 2>&1 &
  started_emulator=true
fi

# Wert aus e2e/konten.env, leer wenn Datei oder Eintrag fehlen. Nur gelesen, nicht ausgeführt: Sonderzeichen sind erlaubt
account() {
  if [ -f e2e/konten.env ]; then sed -n "s/^$1=//p" e2e/konten.env | head -n 1 | tr -d '\r'; fi
}

# Erster Wert zu einem Schlüssel aus google-services.json, ohne zusätzliche Programme wie jq
firebase_value() {
  sed -n "s/.*\"$1\": *\"\([^\"]*\)\".*/\1/p" app/google-services.json | head -n 1
}

MAESTRO_ELISE_EMAIL=elise@radio-app.test
MAESTRO_TOM_EMAIL=tom@radio-app.test
MAESTRO_HOERER_EMAIL=$(account HOERER_EMAIL)
MAESTRO_HOERER_PASSWORT=$(account HOERER_PASSWORT)
MAESTRO_MODERATION_PASSWORT=$(account MODERATION_PASSWORT)
if [ -z "$MAESTRO_HOERER_EMAIL" ]; then read -r -p "E-Mail des Testkontos (Hörer:in): " MAESTRO_HOERER_EMAIL; fi
if [ -z "$MAESTRO_HOERER_PASSWORT" ]; then read -r -s -p "Passwort des Testkontos: " MAESTRO_HOERER_PASSWORT; echo; fi
if [ -z "$MAESTRO_MODERATION_PASSWORT" ]; then
  read -r -s -p "Passwort der Moderation (Elise und Tom): " MAESTRO_MODERATION_PASSWORT; echo
fi
MAESTRO_FIREBASE_PROJECT=$(firebase_value project_id)
MAESTRO_FIREBASE_API_KEY=$(firebase_value current_key)

if $started_emulator; then
  echo "Warte, bis der Emulator bereit ist …"
  "$adb" wait-for-device
  for _ in $(seq 1 90); do
    if [ "$("$adb" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; then break; fi
    sleep 2
  done
  if [ "$("$adb" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" != 1 ]; then
    echo "Der Emulator ist nach drei Minuten noch nicht bereit. Einfach noch einmal starten." >&2
    exit 1
  fi
fi

# Nur ein Lauf gleichzeitig: Ein zweiter würde die App unter dem ersten neu installieren
lock=build/e2e/laeuft
mkdir -p build/e2e
if ! mkdir "$lock" 2>/dev/null; then
  echo "Es läuft schon ein E2E-Test. Falls nicht, den Ordner $lock löschen." >&2
  exit 1
fi
trap 'rmdir "$lock"' EXIT

echo "App wird gebaut und installiert …"
# Vor dem Export der Passwörter, Gradle braucht sie nicht. radio.stubs=false gilt auch, wenn local.properties Stubs einschaltet
if ! sh ./gradlew installDebug -Pradio.stubs=false "-Pradio.e2eCoverage=$coverage" -q; then
  echo "App nicht installiert. Läuft der Emulator?" >&2
  exit 1
fi

out="build/e2e/$(date +%Y-%m-%d_%H%M%S)"
raw="$out/maestro"
mkdir -p "$raw"
# Maestro schreibt Passwörter im Klartext in seine Protokolle, deshalb nur Bilder und Video behalten, auch nach Abbruch
keep_media() {
  find "$raw" -type f \( -name "*.png" -o -name "*.mp4" \) -exec mv -f {} "$out/" \;
  rm -rf "$raw"
  rmdir "$lock"
}
trap keep_media EXIT

export MAESTRO_ELISE_EMAIL MAESTRO_TOM_EMAIL MAESTRO_MODERATION_PASSWORT MAESTRO_HOERER_EMAIL MAESTRO_HOERER_PASSWORT
export MAESTRO_FIREBASE_PROJECT MAESTRO_FIREBASE_API_KEY
# Zum Messen alte Messdaten auf dem Gerät löschen, sie würden sonst mitgezählt
if $coverage; then
  "$adb" shell run-as com.iu.radio_app rm -f files/coverage.ec
  rm -rf app/build/reports/coverage/e2e
fi

# Keine Nutzungsdaten an Maestro
export MAESTRO_CLI_NO_ANALYTICS=1 MAESTRO_CLI_ANALYSIS_NOTIFICATION_DISABLED=true
# Sonst sind Umlaute unter Windows kaputt
export JAVA_OPTS="${JAVA_OPTS:-} -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"

echo "Test läuft."
echo
# Die Konsole zeigt nur die Abschnitte, also Zeilen ohne Einrückung. Alle Einzelschritte stehen in ablauf.log,
# dort stehen für Passwörter nur die Namen der Variablen.
result=0
"$maestro" test "--test-output-dir=$raw" "--debug-output=$raw" e2e/happy-path.yaml 2>&1 |
  while IFS= read -r line; do
    line=${line%$'\r'}
    printf '%s\n' "$line" >> "$out/ablauf.log"
    case "$line" in
      " "*) ;;
      *"... COMPLETED") printf '  ✓ %s\n' "${line%... COMPLETED}" ;;
      *"... FAILED") printf '  ✗ %s\n' "${line%... FAILED}" ;;
    esac
  done || result=$?

# Die App schreibt die Messdaten, wenn sie am Ende in den Hintergrund geht (CoverageDump.kt)
if $coverage; then
  if "$adb" exec-out run-as com.iu.radio_app cat files/coverage.ec > "$out/coverage.ec" && [ -s "$out/coverage.ec" ] &&
    sh ./gradlew coverageReportFromData "-Pradio.coverageData=$PWD/$out/coverage.ec" -Pradio.coverageName=e2e -q &&
    [ -f app/build/reports/coverage/e2e/report.xml ]; then
    echo
    echo "Abdeckung des Tests: app/build/reports/coverage/e2e/html/index.html"
  else
    rm -f "$out/coverage.ec"
    echo
    echo "Abdeckung nicht gemessen: Die App hat keine Messdaten geschrieben." >&2
  fi
fi

echo
if [ "$result" -eq 0 ]; then
  echo "Bestanden. Video und Screenshots: $out"
else
  echo "Fehlgeschlagen. Gescheiterte Schritte:"
  grep -E "FAILED|Error:|not found|not visible" "$out/ablauf.log" | head -n 8 ||
    echo "  keiner, Maestro kam nicht bis zum ersten Schritt. Emulator neu starten und noch einmal versuchen."
  echo "Alle Schritte: $out/ablauf.log, Screenshot der Fehlerstelle: $out"
fi
exit "$result"
