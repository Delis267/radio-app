# Entscheidung
Wir testen nach der Testpyramide: viele schnelle Tests unten, wenige umfassende oben.
Das Repository-Interface ist die einzige Naht für Fakes. Unit-Tests prüfen von beiden Seiten bis zu ihr.

![Testpyramide mit Laufzeiten](../diagrams/testarchitektur.png)

Laufzeiten lokal gemessen im Dezember 2026, je Ebene insgesamt und ohne Kompilieren.

| Testart | Umfang | Fake | Ort |
|---|---|---|---|
| Unit-Test, UI-Seite | ViewModel bis zum Interface | Fake-Repository | `src/test` |
| Unit-Test, Datenseite | Interface bis zur Stub-Implementierung, dazu Modelle | keiner | `src/test` |
| Architekturtest | Schichten und Pakete aus ADR 003 und 004 | keiner | `ArchitekturTest` (Konsist) |
| Use-Case-Test (Durchstich) | wenige Tests durch alle Schichten mit echtem Hilt-Graphen, bedient wie von Nutzer:innen | keiner, Stubs und stillstehender Sender | `src/test/…/usecase` (Robolectric) |
| E2E-Test | ein Happy Path über beide Rollen, App auf dem Emulator mit echtem Firebase | keiner | `e2e/` (Maestro), nur lokal |

- Fakes liegen in `src/test/java/com/iu/radio_app/data/<thema>/Fake<Thema>Repository.kt`.
- ViewModel-Tests dürfen statt eines Fakes den Stub nutzen, solange er reicht. Einen Fake gibt es, sobald ein Test Fehler oder Verzögerungen braucht, z. B. beim Bewerten.
- Ausnahme: `RequestUpNextViewModel` hängt am `SongRequestWatcher`, nicht an einem Repository. Sein Test nutzt deshalb den echten Watcher mit Stub und Sender, die Logik des Watchers prüft `SongRequestWatcherTest`.
- Unterhalb der UI-Seite und innerhalb der Datenseite wird nichts gefaked.
- Fake und Stub bestehen denselben Vertragstest, damit beide dasselbe Verhalten abbilden. Bisher gibt es ihn nur für die Anmeldung.
- Composables haben keine eigenen Tests, die Use-Case-Tests bedienen sie mit.
- Use-Case-Tests folgen dem Use-Case-Diagramm und sind nach „Angenommen, Wenn, Dann“ aufgebaut, ohne BDD-Framework.
  Sie laufen immer gegen die Stubs (`StubDataModule`), auch ohne `radio.stubs=true`.
- Firestore-Implementierungen testet die CI nicht. Das Bewerten der Moderation deckt der E2E-Test ab,
  alles andere wird von Hand im gemeinsamen Firebase-Projekt geprüft (ADR 003).
  Logik ohne Firebase-Typen, z. B. die Berechnung des Senderablaufs (ADR 011), liegt außerhalb davon und wird auf der JVM getestet.
- Der E2E-Test läuft vor einer Abgabe von Hand mit `e2e/happy-path.sh`. Er nutzt ein eigenes Testkonto und löscht seine Bewertung danach wieder.
  Passwörter stehen in `e2e/konten.env`, die nicht eingecheckt wird, oder werden abgefragt.
- Alle anderen automatischen Tests laufen auf der JVM und damit in `./gradlew check`.
- `src/androidTest` enthält nur Tests, die ein Gerät brauchen, und läuft nur lokal.

# Begründung
Die meisten Tests laufen schnell auf der JVM. Der Vertragstest stellt sicher, dass beide Seiten
an der Naht zusammenpassen, die Use-Case-Tests prüfen die Verdrahtung.
Zusammen decken diese Tests alle Schichten außer der Firestore-Anbindung ab, ohne Emulator in CI.
Architekturtests halten die Schichten getrennt, ohne dass es im Review jemandem auffallen muss.
Der E2E-Test zeigt, dass App und echtes Firebase zusammenpassen. Er ist langsam und braucht Konten, deshalb gibt es nur einen.
Robolectric deckt alles ab, was die App braucht, nur System-UI wie Edge-to-Edge nicht.
Automatische Firestore-Tests bräuchten den Firebase-Emulator, den wir nicht nutzen (ADR 003).
Gegen das gemeinsame Projekt würden sie in der CI bei jedem Pull Request die Daten des Teams verändern.
Weil Firestore-Implementierungen nur Daten übersetzen, reichen für ein Uni-Projekt der eine E2E-Test und die Prüfung von Hand.

# Alternativen
- Fakes oder Mocks auf jeder Schicht, mehr Doubles, die vom echten Verhalten abweichen können.
- Überwiegend Tests durch alle Schichten, langsam, brauchen Emulator und zeigen schlecht, wo ein Fehler liegt.
- Firestore-Tests gegen den Firebase-Emulator, sicherer, aber Firebase CLI und Node für alle, und in CI hoher Einrichtungsaufwand.
- Gerätetests auf Emulator in CI, langsam und wackelig, bringen gegenüber Robolectric kaum mehr.
- Cucumber für die Use-Case-Tests. Szenarien wären auch ohne Kotlin lesbar, aber niemand außerhalb der Gruppe liest sie mit,
  und jeder Schritt bräuchte eine zusätzliche Zuordnung zum Code.
- E2E-Test in der CI. Braucht dort Emulator, Netzwerk und Passwörter, und ein Ausfall von Firebase würde Pull Requests blockieren.
