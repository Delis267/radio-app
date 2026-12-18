# Entscheidung
Die App ist eine Companion-App zu einem Sender, den es nicht gibt. Wir trennen die Daten des Senders von den Daten der App
(Stand der Umsetzung siehe unten):

- **Senderdaten stehen fest im Code**, im simulierten Sender unter `data/radio`:
  Sendeplan aus Sendungen mit Moderation (`Show`, `Host`) und je einer Playlist (`Track`),
  dazu Startzeitpunkt und Takt (eine Minute je Titel). Ein Titel kann in mehreren Sendungen laufen, der Katalog sind alle Titel, jeder einmal.
  Die App liest sie nur, so wie sie es bei einem echten Sendesystem über dessen Schnittstelle täte.
- **Alles, was vom Sender kommt, liefert `RadioRepository`** in `data/radio`: Programm, „Jetzt läuft“, Playlists und Katalog samt Suche.
  Die Songsuche gehört damit zum Sender, nicht zu den Songwünschen, die nur Daten der App sind.
  Einzige Implementierung ist `SimulatedStation`. ViewModels und andere Repositories kennen nur das Interface.
- **Den Ablauf berechnet der simulierte Sender** aus Senderdaten und Uhrzeit:
  Ab dem Startzeitpunkt spielt jede Sendung ihre Playlist im Takt. Ist sie durch, folgt ohne Lücke die nächste Sendung,
  nach der letzten wieder die erste. Daraus ergeben sich laufende Sendung, „Jetzt läuft“ und die Playlist.
  Nichts davon wird gespeichert, alle Geräte mit demselben Stand berechnen ohne Absprache dasselbe.
- Die Reihenfolge legt allein der Sender fest. Wünsche ändern sie nicht.
- **Firestore enthält nur Daten der App** (ADR 003): `songRequests`, `songSuggestions` und `ratings`.
  Hörer:innen schreiben nur eigene Dokumente. Die Moderation liest und löscht nur Vorschläge.
- Beide Seiten sind nur über IDs der Senderdaten verknüpft (`trackId`, `showId`, `hostId`).
  Diese IDs ändern sich nie, neue Einträge sind jederzeit möglich.
  Alle Ausgaben einer Sendung teilen sich eine `showId`, bewertet wird also die Sendung als Ganzes, nicht die einzelne Ausgabe.
  Daten der App mit einer unbekannten ID werden übersprungen statt die App abstürzen zu lassen.
- Ob ein Wunsch gespielt wurde, wird nicht gespeichert, sondern abgeleitet:
  Er gilt als gespielt, wenn sein Titel laut berechneter Playlist nach dem Zeitpunkt des Wunschs lief.
- Gespielte Wünsche werden aus Firestore gelöscht. Das übernimmt die App der Person, die sich den Titel gewünscht hat,
  sobald sie das Spielen bemerkt. Kein Client darf fremde Wünsche löschen.
- Vorschläge, die die Moderation wegwischt, werden aus Firestore gelöscht.
- Mit Beispieldaten, die nicht verschwinden sollen, testen wir lokal mit den Stubs (`radio.stubs=true`), nicht gegen Firebase.
- Bekannte Lücke, bewusst hingenommen: Die App bemerkt das Spielen nur, solange sie läuft, und nur am gerade laufenden Titel.
  Ist sie geschlossen, während der Titel läuft, bleibt der Wunsch in Firestore, bis der Titel wieder bei offener App läuft.
  Die Ansichten filtern gespielte Wünsche nicht selbst heraus. Die Moderation sieht solche Wünsche deshalb weiter als offen.
  Bevorzugt wäre ein Backend, das gespielte Wünsche für alle löscht (siehe Alternativen).

# Umsetzung
Stand heute: Bewertungen, Songwünsche und Vorschläge liegen in Firestore.
Der Schalter für Benachrichtigungen und die KI-Zusammenfassungen liegen im Speicher des Geräts.

```mermaid
flowchart LR
    VM["ViewModels"]

    subgraph CODE["Fest im Code: data/radio"]
        direction TB
        RR["RadioRepository"]
        ST["SimulatedStation<br/>Sendeplan: Sendungen, Moderation, Playlists<br/>Katalog und Suche<br/>Ablauf aus der Uhrzeit, 1 Titel je Minute"]
        RR --- ST
    end

    subgraph MEM["Im Speicher des Geräts"]
        direction TB
        NR["StubNotificationSettingsRepository<br/>Schalter für Benachrichtigung"]
        MSR["InMemoryModerationSummaryRepository<br/>letzte Zusammenfassung je Moderation"]
    end

    subgraph FB["Firebase-Projekt radio-app-iu"]
        direction TB
        AUTH["Authentication, E-Mail und Passwort<br/>uid = userId"]
        RAT[("ratings")]
        SRQ[("songRequests")]
        SUG[("songSuggestions")]
        AI["Firebase AI Logic<br/>Gemini"]
    end

    FRR["FirestoreRatingRepository"]
    FSR["FirestoreSongRequestRepository<br/>Songwünsche, Vorschläge"]
    W["SongRequestWatcher<br/>kommt als Nächstes, gespielt"]
    UN["UpNextNotifier<br/>SystemUpNextNotifier"]
    GEN["SummaryGenerator<br/>GeminiSummaryGenerator<br/>Stub: StubSummaryGenerator"]

    VM --> RR
    VM --> FSR
    VM --> NR
    VM --> FRR
    VM --> MSR
    VM -- "upcoming" --> W
    W -- "upNext, nowPlaying" --> RR
    W -- "offene Wünsche, markPlayed" --> FSR
    W -- "Schalter" --> NR
    W -- "App nicht offen" --> UN
    MSR --> GEN
    GEN --> AI
    FSR -- "Katalog" --> RR
    FRR -- "angemeldete Person" --> AUTH
    FRR --> RAT
    FSR -- "angemeldete Person" --> AUTH
    FSR --> SRQ
    FSR --> SUG
    RAT -. "trackId / showId / hostId" .-> ST
    SRQ -. "trackId" .-> ST
```

**Simulierter Sender** (`data/radio`)
- `RadioRepository` liefert laufende Sendung, „Jetzt läuft“, Playlists, Sendungen je Moderation, Katalog, Suche und die Moderationen.
- Jede Moderation (`Host`) hat eine E-Mail, z. B. `elise@radio-app.test`. Wer sich damit anmeldet, ist diese Moderation
  und sieht die Tabs der Moderation, alle anderen sind Hörer:innen. Eine neue Moderation ist ein Commit plus ein Konto in der Console.
- `SimulatedStation` ist die einzige Implementierung, in beiden Betriebsarten. Sie läuft im `@ApplicationScope`.
- Startzeitpunkt ist der 1. Januar 2026, 00:00 UTC. Drei Sendungen laufen nacheinander: „Sendung mit Elise“ und „Sendung mit Tom“
  mit je fünf eigenen Titeln, danach „Sunday Blues“ (Elise) mit sieben Titeln aus den beiden anderen. Der Katalog hat zehn Titel.
- Bilder gehören zu den Senderdaten und liegen in `app/src/main/assets`: Fotos unter `hosts/{hostId}.png`,
  Cover unter `covers/{trackId}.jpg`. Der Sender liefert sie als URL (`file:///android_asset/…`) in `Host.photoUrl`
  und `Track.coverUrl`, die UI lädt sie mit Coil. Ein echter Sender würde normale URLs liefern.
  Solange ein Bild lädt, bleibt die Fläche leer. Fehlt es, zeigt die UI einen Platzhalter.
  Alle zehn Titel haben ein Cover. Toms Foto ist echt, Elises ist vorerst eine Kopie des Platzhalterbilds.

**Firestore** (Projekt `radio-app-iu`)
- Alle melden sich mit E-Mail und Passwort an (`FirebaseAuthRepository`), Konten gibt es nur über die Firebase Console.
  Die `uid` des Kontos ist die `userId`, sie bleibt auf jedem Gerät dieselbe.
- `ratings/{userId}_{targetType}_{targetId}`, Aufbau in `RatingDocument`:

  | Feld | Inhalt |
  |---|---|
  | `userId` | `uid` des angemeldeten Kontos |
  | `email` | E-Mail des angemeldeten Kontos, angezeigt als Name, bei älteren Bewertungen fehlend |
  | `targetType` | `song`, `show` oder `moderation` |
  | `targetId` | `trackId`, `showId` oder `hostId` aus dem Sender |
  | `stars` | 1 bis 5 |
  | `comment` | Text bis 800 Zeichen oder `null` |
  | `createdAt` | Zeitstempel des Servers |

- Die feste Dokument-ID sorgt dafür, dass eine neue Bewertung die alte derselben Person ersetzt.
- Durchschnitt, Anzahl je Sternzahl und Kommentare rechnet die App selbst aus den Dokumenten eines Ziels. Änderungen kommen live.
- `firestore.rules`: Lesen dürfen alle Angemeldeten. Schreiben und Löschen darf jede Person nur ihr eigenes Dokument.
  Die Regeln prüfen ID, Felder und Wertebereiche. Alles andere ist gesperrt.
- `songRequests/{userId}_{trackId}`, Aufbau in `SongRequestDocument`. Ein Dokument ist ein offener Wunsch:

  | Feld | Inhalt |
  |---|---|
  | `userId` | `uid` des angemeldeten Kontos |
  | `trackId` | `trackId` aus dem Katalog des Senders |
  | `createdAt` | Zeitstempel des Servers |

  Die feste ID erlaubt je Person höchstens einen offenen Wunsch pro Titel. Die Regeln erlauben nur Anlegen und Löschen, kein Ändern.
  Gespielte Wünsche löscht die App der wünschenden Person mit `SongRequestRepository.markPlayed`,
  ausgelöst vom `SongRequestWatcher`, sobald der Titel läuft. Im Stub wird der Wunsch stattdessen im Speicher als `PLAYED` markiert.
- `songSuggestions/{automatische ID}` mit `userId`, `text` (1 bis 80 Zeichen) und `createdAt`.
  Hörer:innen legen an, die Moderation löscht (`deleteSuggestion`), Ändern ist gesperrt.
- Wischt die Moderation einen Vorschlag weg, blendet die UI ihn sofort aus und bietet in der Snackbar „Rückgängig“ an.
  Gelöscht wird erst, wenn die Snackbar ohne Rückgängig schließt. Schlägt das Löschen fehl, erscheint der Vorschlag wieder,
  und die Snackbar bietet „Erneut versuchen“ an.

**Betriebsarten** (ADR 003)
- Anmeldung, Bewertungen, Songwünsche und Vorschläge kommen standardmäßig aus Firebase, mit `radio.stubs=true` aus den Stubs.
  Der Stub kennt `demo@radio.app` (Hörer:in) und `elise@radio-app.test` (Moderation), beide mit Passwort `demo123`.
- Der Schalter für Benachrichtigungen liegt in beiden Betriebsarten in einem Stub im Speicher.
- Zusammenfassungen erzeugt standardmäßig Gemini über Firebase AI Logic (`GeminiSummaryGenerator`), mit `radio.stubs=true` der `StubSummaryGenerator`.
  Die letzte Zusammenfassung je Moderation hält `ModerationSummaryRepository` in beiden Betriebsarten nur im Speicher.

**Songwünsche und Benachrichtigung**
- Die Repositories für Songwünsche speichern nur. Den Ablauf übernimmt `SongRequestWatcher`, egal wo die Wünsche liegen:
  - Läuft ein gewünschter Titel als Nächstes (`RadioRepository.upNext`), meldet er das einen Titel vorher,
    damit man das Radio einschalten kann. Bei offener App als Banner, sonst über den Out-Port `UpNextNotifier`
    als System-Benachrichtigung, wenn eingeschaltet (`NotificationSettingsRepository`).
    Kommt der Titel schon direkt als Nächstes, erscheint die Meldung sofort nach dem Wünschen.
  - Läuft der Titel, markiert er den Wunsch als gespielt (`markPlayed`, in Firestore gelöscht). Die Regel dafür steht in `SongRequest.isFulfilledBy`.
- Kein Push über Firebase Cloud Messaging: Senden bräuchte Cloud Functions (Blaze-Tarif) oder einen Service-Account-Schlüssel,
  und nur die App kennt den Ablauf. Die Meldung kommt deshalb nur, solange der Prozess der App lebt.
- Ausblick mit einem echten Sender: Der Watcher funktioniert weiter, solange die App läuft, er hängt nur an `RadioRepository`.
  Für Meldungen bei beendeter App müsste aber ein Backend entscheiden: Es erfährt vom Sender den nächsten Titel,
  sucht die offenen Wünsche dafür und schickt per FCM eine Nachricht an die Geräte (FCM-Token z. B. unter `users/{uid}`).
  Das Backend löscht dann auch gespielte Wünsche. In der App bleibt nur das Zeigen über `UpNextNotifier`.
  „Nur `SimulatedStation` ersetzen“ (siehe Begründung) gilt also für Programm und Katalog, nicht für diese Meldungen.

# Begründung
Die App wird nie veröffentlicht, alle im Team bauen sie aus Git.
Eine Änderung an den Senderdaten ist damit nur ein Commit und erreicht nach dem nächsten Pull alle.
In der App ändert niemand Senderdaten, auch die Moderation nicht. Deshalb müssen sie nicht in einer geteilten Datenbank liegen.
So nutzen wir Firestore nur für Daten, die Geräte untereinander teilen, und brauchen weder Seed-Skript noch Service-Account-Schlüssel.
Der simulierte Sender ist in beiden Betriebsarten (ADR 003) derselbe, nur die Daten der App kommen aus Stubs oder Firestore.
Gäbe es den Sender doch, würde nur `SimulatedStation` durch eine andere Implementierung von `RadioRepository` ersetzt,
die die Schnittstelle des Senders anspricht.
Weil niemand den Ablauf schreibt, brauchen wir weder Cloud Functions, die es nur im kostenpflichtigen Blaze-Tarif gibt,
noch ein Skript, das neben der App laufen muss.
Durch das Löschen bleiben in Firestore nur offene Wünsche, solange die App der wünschenden Person beim Spielen läuft,
und eine Meldung „Wunsch gespielt“ kommt höchstens einmal.
Gelöschte Vorschläge halten die Liste der Moderation kurz. „Rückgängig“ fängt versehentliches Wischen ab, ohne Bestätigungsdialog.
Weil Löschen in Firestore endgültig ist, testen wir mit Beispieldaten im Stub.
Die Lücke bei geschlossener App nehmen wir hin: Es ist ein Studienprojekt ohne Budget, ein Backend mit Blaze-Tarif
oder dauerhaftem Betrieb kommt dafür nicht in Frage.
Der berechnete Ablauf ist in Tests mit fester Uhr vorhersagbar (ADR 006).

# Alternativen
- Senderdaten in Firestore unter `stations/{stationId}`, für Clients nur lesbar.
  Änderungen ohne neuen Build, aber dafür Seed-Skript oder Pflege über die Console, und ohne Veröffentlichung bringt das keinen Vorteil.
- Senderdaten in einer eigenen Firestore-Datenbank im selben Projekt.
  Wie oben, zusätzlich zwei Datenbanken in App, Regeln und Console, und das kostenlose Kontingent gilt nur für die Standard-Datenbank.
- Auch den Ablauf in Firestore speichern (`station/live`, Playlist), geschrieben von
  - einer Cloud Function per Zeitplan: braucht den Blaze-Tarif.
  - einem Simulator-Skript mit Admin SDK: Das Radio läuft nur, solange jemand das Skript startet.
  - der App, eine Transaktion sorgt dafür, dass nur ein Gerät weiterschaltet:
    Läuft nur, solange irgendeine App offen ist, und die Regeln müssten Clients die Senderdaten schreiben lassen.
- Gespielte Wünsche in jeder Ansicht selbst herausfiltern, z. B. in der Ansicht der Moderation.
  Die Liste stimmt dann auch bei geschlossener App, aber `RadioRepository` bräuchte eine Abfrage „wann lief Titel X zuletzt“,
  und gefiltert werden müsste vor dem Zusammenfassen je Titel, also für jeden einzelnen Wunsch.
- Ein Backend, das gespielte Wünsche für alle löscht (Cloud Function per Zeitplan oder Skript mit Admin SDK).
  Die Liste stimmt immer, aber es braucht den Blaze-Tarif oder einen Service-Account-Schlüssel und einen dauerhaften Betrieb.
  Mit Budget wäre das die bevorzugte Lösung.
- Vorschläge nicht löschen, sondern als erledigt markieren. Nichts geht verloren, aber die Regeln müssten der Moderation
  das Ändern fremder Dokumente erlauben, und die Sammlung wächst ohne Ende.
- Simulator mit eigenem Takt ab App-Start (wie bisher `StubRadio`).
  Einfach, aber jedes Gerät zeigt einen anderen Titel, und ob ein Wunsch gespielt wurde, hinge vom Gerät ab.
- Sendungen zu festen Tageszeiten statt im Wechsel nach jeder Playlist. Realistischer, aber braucht eine Zeitzone
  (`kotlinx-datetime`), und beim Testen sieht man tagsüber nur einen Teil der Sendungen.
- Eine eigene `showId` je Ausgabe. Bewertungen ließen sich einer Ausgabe zuordnen, aber eine Ausgabe dauert nur wenige Minuten,
  sodass jede kaum Bewertungen bekäme.
