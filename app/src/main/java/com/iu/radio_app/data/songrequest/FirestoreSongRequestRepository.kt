package com.iu.radio_app.data.songrequest

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.iu.radio_app.data.auth.AuthRepository
import com.iu.radio_app.data.firebase.instantOf
import com.iu.radio_app.data.firebase.orOnError
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.SongSuggestion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * [SongRequestRepository] auf Firestore mit Live-Updates (ADR 003, ADR 011).
 * Aufbau der Dokumente in [SongRequestDocument] und [SongSuggestionDocument].
 *
 * Ein Dokument ist ein offener Wunsch, [markPlayed] löscht es. Ob ein Wunsch gespielt ist, erkennt [SongRequestWatcher].
 * Lesefehler werden geloggt und als „keine Wünsche“ geliefert, nach erneuter Anmeldung wird wieder gelesen, Schreibfehler kommen als [Result.failure] zurück.
 */
@Singleton
class FirestoreSongRequestRepository
    @Inject
    constructor(
        private val db: FirebaseFirestore,
        private val auth: AuthRepository,
        private val radio: RadioRepository,
    ) : SongRequestRepository {
        private val requests get() = db.collection(SongRequestDocument.COLLECTION)
        private val suggestions get() = db.collection(SongSuggestionDocument.COLLECTION)

        /** ID der angemeldeten Person, `null` ohne Anmeldung. Wechselt die Person, laufen alle Abfragen neu. */
        private val userId: Flow<String?> = auth.currentUser.map { it?.id }.distinctUntilChanged()

        override suspend fun request(trackId: String): Result<SongRequest> =
            runCatching {
                val track = radio.catalog.find { it.id == trackId } ?: throw NoSuchElementException("Track $trackId not in catalog")
                val uid = checkNotNull(auth.currentUser.first()?.id) { "Wünschen nur mit Anmeldung" }
                val document = requests.document(SongRequestDocument.id(uid, trackId))
                // Die Regeln erlauben kein Überschreiben, vorher prüfen gibt die passende Meldung statt eines allgemeinen Fehlers
                if (document.get().await().exists()) throw AlreadyRequestedException()
                document
                    .set(SongRequestDocument.fields(uid, trackId) + (SongRequestDocument.CREATED_AT to FieldValue.serverTimestamp()))
                    .await()
                Log.i(TAG, "Wunsch ${document.id} angelegt: ${track.artist} – ${track.title}")
                // Zeit des Geräts als Schätzung, gespeichert ist die des Servers
                SongRequest(document.id, track, Clock.System.now(), SongRequest.Status.OPEN)
            }.onFailure { Log.w(TAG, "Wunsch $trackId nicht gespeichert", it) }

        override suspend fun suggest(artistAndTitle: String): Result<Unit> =
            runCatching {
                val text = artistAndTitle.trim()
                require(text.isNotEmpty()) { "Suggestion must not be blank" }
                require(text.length <= SongRequestRepository.MAX_SUGGESTION_LENGTH) { "Suggestion too long" }
                val uid = checkNotNull(auth.currentUser.first()?.id) { "Vorschlagen nur mit Anmeldung" }
                suggestions
                    .add(SongSuggestionDocument.fields(uid, text) + (SongSuggestionDocument.CREATED_AT to FieldValue.serverTimestamp()))
                    .await()
                Log.i(TAG, "Vorschlag eingereicht: \"$text\"")
            }.onFailure { Log.w(TAG, "Vorschlag nicht gespeichert", it) }
                .map { }

        @OptIn(ExperimentalCoroutinesApi::class)
        override val openRequests: Flow<List<SongRequest>> =
            userId
                .flatMapLatest { id ->
                    if (id == null) {
                        flowOf(emptyList())
                    } else {
                        // Sortiert auf dem Gerät statt mit orderBy, das bräuchte einen zusammengesetzten Index im Projekt
                        requests
                            .whereEqualTo(SongRequestDocument.USER_ID, id)
                            .snapshots()
                            .map { snapshot -> snapshot.documents.mapNotNull { it.toSongRequest() }.sortedByDescending { it.requestedAt } }
                            .orOnError(TAG, "Offene Wünsche", emptyList())
                    }
                }

        @OptIn(ExperimentalCoroutinesApi::class)
        override val requestedTracks: Flow<List<RequestedTrack>> =
            userId
                .flatMapLatest { id ->
                    if (id == null) {
                        flowOf(emptyList())
                    } else {
                        requests
                            .snapshots()
                            .map { snapshot -> SongRequestDocument.requestedTracks(snapshot.documents.mapNotNull { it.toSongRequest() }) }
                            .orOnError(TAG, "Gewünschte Titel", emptyList())
                    }
                }

        /** Alle Vorschläge, die Regeln lassen jede angemeldete Person lesen. Sortiert auf dem Gerät wie [openRequests]. */
        @OptIn(ExperimentalCoroutinesApi::class)
        override val allSuggestions: Flow<List<SongSuggestion>> =
            userId
                .flatMapLatest { id ->
                    if (id == null) {
                        flowOf(emptyList())
                    } else {
                        suggestions
                            .snapshots()
                            .map { snapshot -> snapshot.documents.mapNotNull { it.toSuggestion() }.sortedByDescending { it.createdAt } }
                            .orOnError(TAG, "Vorschläge", emptyList())
                    }
                }

        /** Löscht den gespielten Wunsch (ADR 011). Ein Fehler wird nur geloggt, der Wunsch bleibt dann offen. */
        override suspend fun markPlayed(requestId: String) {
            runCatching { requests.document(requestId).delete().await() }
                .onSuccess { Log.i(TAG, "Wunsch $requestId gespielt und gelöscht") }
                .onFailure { Log.w(TAG, "Wunsch $requestId nicht gelöscht", it) }
        }

        /** Löschen dürfen laut `firestore.rules` nur die Moderationen. */
        override suspend fun deleteSuggestion(id: String): Result<Unit> =
            runCatching { suggestions.document(id).delete().await() }
                .onSuccess { Log.i(TAG, "Vorschlag $id gelöscht") }
                .onFailure { Log.w(TAG, "Vorschlag $id nicht gelöscht", it) }
                .map { }

        private fun DocumentSnapshot.toSongRequest(): SongRequest? {
            val fields = data ?: return null
            return SongRequestDocument.toSongRequest(id, fields, instantOf(SongRequestDocument.CREATED_AT), radio.catalog).also {
                if (it == null) Log.w(TAG, "Wunsch ${reference.path} unvollständig oder unbekannt, übersprungen")
            }
        }

        private fun DocumentSnapshot.toSuggestion(): SongSuggestion? {
            val fields = data ?: return null
            return SongSuggestionDocument.toSuggestion(id, fields, instantOf(SongSuggestionDocument.CREATED_AT)).also {
                if (it == null) Log.w(TAG, "Vorschlag ${reference.path} unvollständig, übersprungen")
            }
        }

        private companion object {
            // Höchstens 23 Zeichen, sonst kürzt Android den Tag unter API 26
            const val TAG = "FirestoreSongRequests"
        }
    }
