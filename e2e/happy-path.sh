#!/usr/bin/env bash
# Startet den E2E-Happy-Path (ADR 006) auf dem laufenden Emulator und zeigt dabei die Bedienung der App.
# Läuft unter macOS, Linux und Windows (Git Bash).
#
#   bash e2e/happy-path.sh           gegen das echte Firebase
#   bash e2e/happy-path.sh --stubs   ohne Netzwerk, um den Ablauf selbst auszuprobieren
#
# Konten: stehen in e2e/konten.env (nicht eingecheckt, jede Person legt sie selbst an), was fehlt, wird abgefragt.
# Drei Zeilen ohne Anführungszeichen: HOERER_EMAIL=…, HOERER_PASSWORT=…, MODERATION_PASSWORT=… (für Elise und Tom dasselbe)
# Die Hörerin braucht ein eigenes Testkonto, das Elise und Tom noch nicht bewertet hat. Die Testbewertung wird am Ende gelöscht.
# Ergebnis: Video, Screenshots und alle Einzelschritte (ablauf.log) in build/e2e, je Lauf ein Ordner.
# Maestro: https://docs.maestro.dev, entweder im PATH oder unter ~/maestro-cli bzw. ~/.maestro.
set -euo pipefail
cd "$(dirname "$0")/.."

case "${1:-}" in
  "") stubs=false ;;
  --stubs) stubs=true ;;
  *) echo "Unbekannte Option: $1 (möglich ist nur --stubs)" >&2; exit 2 ;;
esac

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
if $stubs; then
  MAESTRO_HOERER_EMAIL=demo@radio.app
  MAESTRO_HOERER_PASSWORT=demo123
  MAESTRO_MODERATION_PASSWORT=demo123
  MAESTRO_FIREBASE_PROJECT=""
  MAESTRO_FIREBASE_API_KEY=""
else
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
# Vor dem Export der Passwörter, Gradle braucht sie nicht
if ! sh ./gradlew installDebug "-Pradio.stubs=$stubs" -q; then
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
