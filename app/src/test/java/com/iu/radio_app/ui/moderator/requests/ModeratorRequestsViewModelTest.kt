package com.iu.radio_app.ui.moderator.requests

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import androidx.lifecycle.ViewModelStore
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.R
import com.iu.radio_app.data.songrequest.FakeSongRequestRepository
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongSuggestion
import com.iu.radio_app.model.Track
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
    fun `Wischen blendet den Vorschlag aus, Rueckgaengig holt ihn zurueck und loescht nicht`() {
        songRequests.suggestions.value = listOf(suggestion("s1"), suggestion("s2"))
        val viewModel = viewModel()

        viewModel.onRemoveSuggestion("s1")
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s2")
        assertThat(viewModel.uiState.value.message).isEqualTo(R.string.moderator_requests_suggestion_removed)

        viewModel.onMessageShown()
        viewModel.onUndoRemove()
        viewModel.onRemovalConfirmed()
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s1", "s2")
        assertThat(viewModel.uiState.value.message).isNull()
        assertThat(songRequests.deleted).isEmpty()
    }

    @Test
    fun `geloescht wird erst, wenn die Snackbar ohne Rueckgaengig zu ist`() {
        songRequests.suggestions.value = listOf(suggestion("s1"), suggestion("s2"))
        val viewModel = viewModel()

        viewModel.onRemoveSuggestion("s1")
        assertThat(songRequests.deleted).isEmpty()

        viewModel.onMessageShown()
        viewModel.onRemovalConfirmed()
        assertThat(songRequests.deleted).containsExactly("s1")
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s2")
    }

    @Test
    fun `Verlassen des Screens loescht den weggewischten Vorschlag, auch wenn das ViewModel schon beendet ist`() {
        songRequests.suggestions.value = listOf(suggestion("s1"))
        val store = ViewModelStore()
        val viewModel = viewModel().also { store.put("requests", it) }
        viewModel.onRemoveSuggestion("s1")

        store.clear()
        viewModel.onRemovalConfirmed()

        assertThat(songRequests.deleted).containsExactly("s1")
    }

    @Test
    fun `naechstes Wischen loescht den vorigen Vorschlag sofort`() {
        songRequests.suggestions.value = listOf(suggestion("s1"), suggestion("s2"), suggestion("s3"))
        val viewModel = viewModel()

        viewModel.onRemoveSuggestion("s1")
        viewModel.onRemoveSuggestion("s2")

        assertThat(songRequests.deleted).containsExactly("s1")
        viewModel.onUndoRemove()
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s2", "s3")
    }

    @Test
    fun `schlaegt Loeschen fehl, erscheint der Vorschlag wieder und Erneut versuchen loescht ihn`() {
        songRequests.suggestions.value = listOf(suggestion("s1"), suggestion("s2"))
        songRequests.failDeletes = true
        val viewModel = viewModel()

        viewModel.onRemoveSuggestion("s1")
        viewModel.onMessageShown()
        viewModel.onRemovalConfirmed()

        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s1", "s2")
        assertThat(viewModel.uiState.value.message).isEqualTo(R.string.moderator_requests_suggestion_delete_failed)
        assertThat(viewModel.uiState.value.failedSuggestionId).isEqualTo("s1")

        songRequests.failDeletes = false
        viewModel.onMessageShown()
        viewModel.onRetryDelete()

        assertThat(songRequests.deleted).containsExactly("s1")
        assertThat(viewModel.uiState.value.visibleSuggestions.map { it.id }).containsExactly("s2")
        assertThat(viewModel.uiState.value.failedSuggestionId).isNull()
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

    private companion object {
        val START: Instant = Instant.parse("2026-11-30T10:00:00Z")
    }
}
