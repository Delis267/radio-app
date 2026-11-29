# Entscheidung
Wir nutzen Firebase (Firestore und Firebase Auth mit E-Mail und Passwort) als Backend. Die App läuft in einer von zwei Betriebsarten:

- **Firestore** (Standard): Alle im Team nutzen dasselbe Firebase-Projekt und teilen dessen Daten.
  Die App wird nie veröffentlicht, das Projekt ist unser gemeinsames Testsystem.
- **Stubs** (`-Pradio.stubs=true`): Stub-Implementierungen ohne Netzwerk, Daten nur im Speicher.

Dabei gilt:
- Firebase-Code liegt nur in Repository-Implementierungen unter `data/` (ADR 004).
- Zu jedem Repository gibt es eine Stub-Implementierung ohne Netzwerk.
- Welche Implementierung genutzt wird, legt ein Hilt-Modul fest (ADR 005).
- Alle melden sich mit E-Mail und Passwort an, Hörer:innen wie Moderation. Konten legt das Team nur in der Firebase Console an,
  Selbstregistrierung und anonyme Anmeldung sind abgeschaltet. Passwörter stehen nicht im Repository.
- Wer Moderation ist, ergibt sich aus der E-Mail der Moderation in den Senderdaten (ADR 011).
- Die Sicherheitsregeln lassen nur Angemeldete lesen und erlauben nur, eigene Daten zu ändern.
- Wir nutzen keinen Firebase-Emulator.
- Service-Account-Schlüssel kommen nie ins Repository.

# Begründung
Ein Backend ist nicht gefordert, wir bauen es als Zusatz.
Firebase erspart uns einen eigenen Server samt Betrieb und liefert Live-Updates,
die z. B. offene Songwünsche in der Ansicht der Moderation brauchen.
Senderdaten wie Katalog, Sendungen, „Jetzt läuft“ und Playlist liegen nicht in Firebase, sie kommen vom simulierten Sender in der App (ADR 011).
Mit einem gemeinsamen Projekt können wir auf verschiedenen Geräten testen,
z. B. eine Moderation auf einem Gerät bewerten und die Bewertung auf einem anderen sehen.
Außer der `google-services.json` im Repository braucht dafür niemand eine Einrichtung.
Weil die Zugangsdaten zur App (`google-services.json`) im Repository liegen, könnte sie jede:r bauen.
Da nur das Team Konten bekommt, kommen nur wir an die Daten, und die Sicherheitsregeln schützen die Daten der anderen.
Der kostenlose Tarif reicht für ein Uni-Projekt.
Mit den Stubs kann jede:r auch ohne Netzwerk an der UI arbeiten, und Unit-Tests laufen ohne Firebase.

# Alternativen
- Firebase-Emulator statt eines gemeinsamen Projekts. Keine Gefahr für gemeinsame Daten,
  aber jede:r hat eigene Daten auf dem eigenen Rechner, und es braucht Firebase CLI und Node.
- Nur Stubs, keine Einrichtung, aber keine geteilten Daten und kein dauerhafter Speicher.
- Eigenes Backend, volle Kontrolle, aber Server, Hosting und Betrieb sind zusätzlicher Aufwand.
- Nur lokale Daten (Room), keine geteilten Daten zwischen Hörer:innen und Moderation möglich.
- Anonyme Anmeldung für alle. Kein Login nötig, aber jede gebaute App kommt an die Daten, und es gibt keine Rollen.
- Rolle als Custom Claim in Firebase Auth. Braucht das Admin SDK mit Service-Account-Schlüssel.
- Rolle in einem Firestore-Dokument je Person. Pflege von Hand in der Console und keine E-Mails im Repository,
  aber die Moderation gehört zu den Senderdaten im Code.
