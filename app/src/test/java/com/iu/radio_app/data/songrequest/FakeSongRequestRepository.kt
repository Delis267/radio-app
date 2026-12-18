package com.iu.radio_app.data.songrequest

import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.SongSuggestion
import com.iu.radio_app.model.Track
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/**
 * Fake für die UI-Seite (ADR 006), wenn ein Test Fehler oder Verzögerungen braucht. Sonst reicht der Stub.
 * - Ansichten der Moderation: Tests setzen [tracks] und [suggestions] direkt.
 *   [deleteSuggestion] entfernt den Vorschlag und merkt ihn in [deleted], mit [failDeletes] schlägt es fehl.
 * - Wünschen und Vorschlagen merken sich [requested] und [suggested]. Mit [pending] warten sie auf den Test, mit [fail] scheitern sie.
 */
class FakeSongRequestRepository : SongRequestRepository {
    val tracks = MutableStateFlow<List<RequestedTrack>>(emptyList())
    val suggestions = MutableStateFlow<List<SongSuggestion>>(emptyList())
    val deleted = mutableListOf<String>()
    var failDeletes = false

    val requested = mutableListOf<String>()
    val suggested = mutableListOf<String>()

    /** Wenn gesetzt, warten [request] und [suggest], bis der Test es freigibt. */
    var pending: CompletableDeferred<Unit>? = null

    /** Wenn `true`, scheitern [request] und [suggest] und speichern nichts. */
    var fail = false

    override val requestedTracks: Flow<List<RequestedTrack>> = tracks
    override val allSuggestions: Flow<List<SongSuggestion>> = suggestions
    override val openRequests: Flow<List<SongRequest>> = emptyFlow()

    override suspend fun deleteSuggestion(id: String): Result<Unit> {
        if (failDeletes) return Result.failure(IllegalStateException("Löschen fehlgeschlagen"))
        deleted += id
        suggestions.update { all -> all.filterNot { it.id == id } }
        return Result.success(Unit)
    }

    override suspend fun request(trackId: String): Result<SongRequest> {
        pending?.await()
        if (fail) return Result.failure(IllegalStateException("offline"))
        requested += trackId
        val track = Track(trackId, "Titel $trackId", "Interpret", null, null, null)
        return Result.success(SongRequest(trackId, track, Instant.DISTANT_PAST, SongRequest.Status.OPEN))
    }

    override suspend fun suggest(artistAndTitle: String): Result<Unit> {
        pending?.await()
        if (fail) return Result.failure(IllegalStateException("offline"))
        suggested += artistAndTitle
        return Result.success(Unit)
    }

    override suspend fun markPlayed(requestId: String) = error("nicht gebraucht")
}
