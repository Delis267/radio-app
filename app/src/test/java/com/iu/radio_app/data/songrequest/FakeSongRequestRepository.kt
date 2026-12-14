package com.iu.radio_app.data.songrequest

import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.SongSuggestion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update

/**
 * Fake für die Ansichten der Moderation (ADR 006): Tests setzen [tracks] und [suggestions] direkt.
 * [deleteSuggestion] entfernt den Vorschlag aus [suggestions] und merkt ihn in [deleted], mit [failDeletes] schlägt es fehl.
 */
class FakeSongRequestRepository : SongRequestRepository {
    val tracks = MutableStateFlow<List<RequestedTrack>>(emptyList())
    val suggestions = MutableStateFlow<List<SongSuggestion>>(emptyList())
    val deleted = mutableListOf<String>()
    var failDeletes = false

    override val requestedTracks: Flow<List<RequestedTrack>> = tracks
    override val allSuggestions: Flow<List<SongSuggestion>> = suggestions
    override val openRequests: Flow<List<SongRequest>> = emptyFlow()

    override suspend fun deleteSuggestion(id: String): Result<Unit> {
        if (failDeletes) return Result.failure(IllegalStateException("Löschen fehlgeschlagen"))
        deleted += id
        suggestions.update { all -> all.filterNot { it.id == id } }
        return Result.success(Unit)
    }

    override suspend fun request(trackId: String): Result<SongRequest> = error("nicht gebraucht")

    override suspend fun suggest(artistAndTitle: String): Result<Unit> = error("nicht gebraucht")

    override suspend fun markPlayed(requestId: String) = error("nicht gebraucht")
}
