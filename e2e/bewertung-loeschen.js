// Löscht die Testbewertungen der Hörerin für Elise und Tom aus Firestore, mit den Rechten dieses Kontos (firestore.rules).
// Löscht nur Bewertungen, die der E2E-Test selbst angelegt hat.
const apiKey = typeof MAESTRO_FIREBASE_API_KEY === 'undefined' ? '' : MAESTRO_FIREBASE_API_KEY
if (!apiKey) throw new Error('Kein API-Key für Firebase. Bitte über e2e/happy-path.sh starten.')

{
  const login = http.post('https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=' + apiKey, {
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: MAESTRO_HOERER_EMAIL, password: MAESTRO_HOERER_PASSWORT, returnSecureToken: true }),
  })
  if (!login.ok) throw new Error('Anmeldung der Hörerin bei Firebase gescheitert, Status ' + login.status)

  const user = json(login.body)
  const headers = { Authorization: 'Bearer ' + user.idToken }

  ;['elise-mueller', 'tom-berger'].forEach(function (hostId) {
    const url =
      'https://firestore.googleapis.com/v1/projects/' + MAESTRO_FIREBASE_PROJECT +
      '/databases/(default)/documents/ratings/' + user.localId + '_moderation_' + hostId
    const found = http.get(url, { headers: headers })
    if (found.status === 404) return
    if (!found.ok) throw new Error('Bewertung nicht lesbar, Status ' + found.status)

    const comment = (json(found.body).fields.comment || {}).stringValue || ''
    if (comment.indexOf('E2E-Test ') !== 0) {
      throw new Error('Dieses Konto hat ' + hostId + ' schon selbst bewertet. Bitte ein eigenes Testkonto nehmen.')
    }
    const deleted = http.delete(url, { headers: headers })
    if (!deleted.ok) throw new Error('Testbewertung nicht gelöscht, Status ' + deleted.status)
  })
}
