# E2E-Test

Eine Hörerin bewertet die Moderation, die gerade läuft. Danach meldet sich diese Moderation an und sieht den Kommentar.
Der Test bedient die App sichtbar auf dem Emulator, gegen das echte Firebase (ADR 006).

## Einmal einrichten

1. [Maestro installieren](https://docs.maestro.dev/maestro-cli/how-to-install-maestro-cli).
   Unter Windows `maestro.zip` nach `C:\Users\<Name>\maestro-cli` entpacken, dann findet das Skript es ohne PATH.
2. `e2e/konten.env` anlegen, ohne Anführungszeichen. Die Datei wird nicht eingecheckt.

   ```
   HOERER_EMAIL=
   HOERER_PASSWORT=
   MODERATION_PASSWORT=
   ```

   - Hörer:in: ein eigenes Testkonto aus der Firebase Console, das Elise und Tom noch nicht bewertet hat.
   - Moderation: das gemeinsame Passwort von `elise@radio-app.test` und `tom@radio-app.test`.

## Starten

Emulator in Android Studio starten, dann im Projektordner (Windows: Git Bash, Mac: Terminal):

```bash
bash e2e/happy-path.sh           # gegen Firebase
bash e2e/happy-path.sh --stubs   # ohne Firebase und ohne Konten, zum Ausprobieren
```

Das Skript baut und installiert die App selbst. Nach `--stubs` bleibt die Stub-Version auf dem Emulator.

## Ergebnis

Jeder Lauf legt einen Ordner unter `build/e2e/` an, mit `video.mp4`, Screenshots und allen Einzelschritten in `ablauf.log`.
`./gradlew clean` löscht ihn, Videos für den Bericht also vorher kopieren. Im Video sind E-Mail-Adressen zu sehen.

## Gut zu wissen

- Die Testbewertung wird am Ende wieder gelöscht, auch nach einem Fehler.
- Jeder Lauf gegen Firebase löst eine Gemini-Anfrage für die KI-Zusammenfassung aus.
- Maestro nicht direkt starten: Es schreibt Passwörter im Klartext in seine Protokolle, das Skript löscht sie.

| Meldung | Lösung |
|---|---|
| App nicht installiert | Emulator starten und warten, bis der Startbildschirm da ist |
| Es läuft schon ein E2E-Test | Läuft keiner mehr, den Ordner `build/e2e/laeuft` löschen |
| Anmeldung der Hörerin gescheitert | E-Mail und Passwort in `konten.env` prüfen |
| Konto hat … schon selbst bewertet | Anderes Testkonto nehmen, der Test löscht nur eigene Bewertungen |
