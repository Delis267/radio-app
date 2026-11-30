package com.iu.radio_app.ui.moderator.requests

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.R
import com.iu.radio_app.data.songrequest.SongRequestRepository
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.SongSuggestion
import com.iu.radio_app.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ModeratorRequestsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val songRequests = FakeSongRequestRepository()

    // Erst nach der Rule anlegen, sonst startet viewModelScope ohne Test-Dispatcher
    private fun viewModel() = ModeratorRequestsViewModel(songRequests)

    @Test
    fun `sortiert standardmaessig nach Haeufigkeit, Platz 1 ist der meistgewuenschte`() {
        songRequests.tracks.value = listOf(requested("b", count = 4, minute = 1), requested("a", count = 1, minute = 3))

        val state = viewModel().uiState.value

        assertThat(state.sort).isEqualTo(RequestSort.FREQUENCY)
        assertThat(state.visibleTracks.map { it.track.id }).containsExactly("b", "a")
    }

    @Test
    fun `Datum sortiert den zuletzt gewuenschten nach oben, erneutes Tippen wieder nach Haeufigkeit`() {
        songRequests.tracks.value = listOf(requested("b", count = 4, minute = 1), requested("a", count = 1, minute = 3))
        val viewModel = viewModel()

        viewModel.onToggleSort()
        assertThat(viewModel.uiState.value.visibleTracks.map { it.track.id }).containsExactly("a", "b")

        viewModel.onToggleSort()
        assertThat(viewModel.uiState.value.sort).isEqualTo(RequestSort.FREQUENCY)
    }

    @Test
    fun `zeigt 5, Mehr anzeigen laedt 5 weitere und verschwindet am Ende`() {
        songRequests.tracks.value = (1..12).map { requested("t$it", count = it, minute = it) }
        val viewModel = viewModel()
        assertThat(viewModel.uiState.value.visibleTracks).hasSize(5)
        assertThat(viewModel.uiState.value.hasMore).isTrue()

        viewModel.onShowMore()
        assertThat(viewModel.uiState.value.visibleTracks).hasSize(10)
        assertThat(viewModel.uiState.value.hasMore).isTrue()

        viewModel.onShowMore()
        assertThat(viewModel.uiState.value.visibleTracks).hasSize(12)
        assertThat(viewModel.uiState.value.hasMore).isFalse()
    }

    @Test
    fun `Umsortieren behaelt die Anzahl sichtbarer Eintraege`() {
        songRequests.tracks.value = (1..12).map { requested("t$it", count = it, minute = it) }
        val viewModel = viewModel()
        viewModel.onShowMore()

        viewModel.onToggleSort()

        assertThat(viewModel.uiState.value.visibleTracks).hasSize(10)
    }

    @Test
    fun `neue Wuensche erscheinen live und duerfen die Reihenfolge aendern`() {
        songRequests.tracks.value = listOf(requested("a", count = 2, minute = 1), requested("b", count = 1, minute = 2))
        val viewModel = viewModel()

        songRequests.tracks.value = listOf(requested("b", count = 3, minute = 5), requested("a", count = 2, minute = 1))

        assertThat(viewModel.uiState.value.visibleTracks.map { it.track.id }).containsExactly("b", "a")
    }

    @Test
    fun `Vorschlaege zeigen 5, Mehr anzeigen laedt 5 weitere und verschwindet am Ende`() {
        songRequests.suggestions.value = (1..7).map { suggestion("s$it") }
        val viewModel = viewModel()
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s1", "s2", "s3", "s4", "s5")
        assertThat(viewModel.uiState.value.hasMoreSuggestions).isTrue()

        viewModel.onShowMoreSuggestions()

        assertThat(viewModel.uiState.value.visibleSuggestions).hasSize(7)
        assertThat(viewModel.uiState.value.hasMoreSuggestions).isFalse()
    }

    @Test
    fun `Wischen blendet den Vorschlag aus, Rueckgaengig holt ihn zurueck`() {
        songRequests.suggestions.value = listOf(suggestion("s1"), suggestion("s2"))
        val viewModel = viewModel()

        viewModel.onRemoveSuggestion("s1")
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s2")
        assertThat(viewModel.uiState.value.message).isEqualTo(R.string.moderator_requests_suggestion_removed)

        viewModel.onMessageShown()
        viewModel.onUndoRemove()
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s1", "s2")
        assertThat(viewModel.uiState.value.message).isNull()
    }

    @Test
    fun `weggewischte Vorschlaege zaehlen bei Mehr anzeigen und Leertext nicht mit`() {
        songRequests.suggestions.value = (1..6).map { suggestion("s$it") }
        val viewModel = viewModel()
        assertThat(viewModel.uiState.value.hasMoreSuggestions).isTrue()

        viewModel.onRemoveSuggestion("s1")
        assertThat(viewModel.uiState.value.visibleSuggestions).hasSize(5)
        assertThat(viewModel.uiState.value.hasMoreSuggestions).isFalse()

        (2..6).forEach { viewModel.onRemoveSuggestion("s$it") }
        assertThat(viewModel.uiState.value.hasSuggestions).isFalse()
    }

    private fun suggestion(id: String) = SongSuggestion(id, "Vorschlag $id", START)

    private fun requested(
        id: String,
        count: Int,
        minute: Int,
    ) = RequestedTrack(Track(id, "Titel $id", "Interpret", null, null, null), count, START + minute.minutes)

    /** Liefert nur [requestedTracks] (wie das Repository meistgewünschte zuerst) und [allSuggestions], mehr braucht die Ansicht nicht. */
    private class FakeSongRequestRepository : SongRequestRepository {
        val tracks = MutableStateFlow<List<RequestedTrack>>(emptyList())
        val suggestions = MutableStateFlow<List<SongSuggestion>>(emptyList())

        override val requestedTracks: Flow<List<RequestedTrack>> = tracks
        override val allSuggestions: Flow<List<SongSuggestion>> = suggestions
        override val openRequests: Flow<List<SongRequest>> = emptyFlow()

        override suspend fun request(trackId: String): Result<SongRequest> = error("nicht gebraucht")

        override suspend fun suggest(artistAndTitle: String): Result<Unit> = error("nicht gebraucht")

        override suspend fun markPlayed(requestId: String) = error("nicht gebraucht")
    }

    private companion object {
        val START: Instant = Instant.parse("2026-11-30T10:00:00Z")
    }
}
