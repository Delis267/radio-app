package com.iu.radio_app.data.songrequest

import android.util.Log
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.SongSuggestion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Datenquelle ohne Netzwerk für die Betriebsart Stubs (ADR 003), Wünsche und Vorschläge liegen nur im Speicher.
 * Kennt nur die eigenen Wünsche, [requestedTracks] zählt daher nur diese.
 * Speichert nur: Wann ein Wunsch gespielt ist, erkennt [SongRequestWatcher]. Vom Sender braucht es nur den Katalog.
 * [clock] stempelt neue Wünsche, in Tests die Uhr des Senders.
 */
@Singleton
class StubSongRequestRepository(
    private val radio: RadioRepository,
    private val clock: Clock,
) : SongRequestRepository {
    @Inject
    constructor(radio: RadioRepository) : this(radio, Clock.System)

    private val requests = MutableStateFlow<List<SongRequest>>(emptyList())
    private val storedSuggestions = MutableStateFlow<List<SongSuggestion>>(emptyList())
    private var nextId = 1
    private var nextSuggestionId = 1

    override suspend fun request(trackId: String): Result<SongRequest> {
        val track = radio.catalog.find { it.id == trackId }
        if (track == null) {
            Log.w(TAG, "Wunsch abgelehnt: Titel $trackId nicht im Katalog")
            return Result.failure(NoSuchElementException("Track $trackId not in catalog"))
        }
        if (requests.value.any { it.track.id == trackId && it.status == SongRequest.Status.OPEN }) {
            Log.w(TAG, "Wunsch abgelehnt: \"${track.title}\" ist bereits offen gewünscht")
            return Result.failure(AlreadyRequestedException())
        }
        val request = SongRequest("request-${nextId++}", track, clock.now(), SongRequest.Status.OPEN)
        requests.update { it + request }
        Log.i(TAG, "Wunsch ${request.id} angelegt: ${track.artist} – ${track.title} (offen: ${requests.value.size})")
        return Result.success(request)
    }

    // TODO: Vorerst aus, wie im FirestoreSongRequestRepository. Zum Aktivieren den Log ersetzen durch:
    //  requests.update { all -> all.map { if (it.id == requestId) it.markedPlayed() else it } }
    override suspend fun markPlayed(requestId: String) {
        Log.i(TAG, "Wunsch $requestId gespielt, würde ihn jetzt als gespielt markieren (vorerst aus)")
    }

    override suspend fun suggest(artistAndTitle: String): Result<Unit> {
        val text = artistAndTitle.trim()
        if (text.isEmpty() || text.length > SongRequestRepository.MAX_SUGGESTION_LENGTH) {
            Log.w(TAG, "Vorschlag abgelehnt: leer oder länger als ${SongRequestRepository.MAX_SUGGESTION_LENGTH} Zeichen")
            return Result.failure(IllegalArgumentException("Suggestion must have 1 to ${SongRequestRepository.MAX_SUGGESTION_LENGTH} characters"))
        }
        storedSuggestions.update { it + SongSuggestion("suggestion-${nextSuggestionId++}", text, clock.now()) }
        Log.i(TAG, "Vorschlag eingereicht: \"$text\" (insgesamt ${storedSuggestions.value.size})")
        return Result.success(Unit)
    }

    override val allSuggestions: Flow<List<SongSuggestion>> = storedSuggestions.map { it.asReversed() }

    override val openRequests: Flow<List<SongRequest>> =
        requests.map { all ->
            all
                .asReversed()
                .filter { it.status == SongRequest.Status.OPEN }
                .also { Log.d(TAG, "Offene Wünsche: ${it.size}") }
        }

    override val requestedTracks: Flow<List<RequestedTrack>> =
        requests.map { all ->
            all
                .filter { it.status == SongRequest.Status.OPEN }
                .groupBy { it.track.id }
                .values
                .map { group -> RequestedTrack(group.first().track, group.size, group.maxOf { it.requestedAt }) }
                .sortedWith(compareByDescending<RequestedTrack> { it.requestCount }.thenByDescending { it.lastRequestedAt })
                .also { Log.d(TAG, "Gewünschte Titel: ${it.size}") }
        }

    private companion object {
        // Höchstens 23 Zeichen, sonst kürzt Android den Tag unter API 26
        const val TAG = "StubSongRequests"
    }
}
