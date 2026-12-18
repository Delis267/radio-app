package com.iu.radio_app.ui.moderator.requests

import androidx.annotation.StringRes
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongSuggestion

/** Sortierung der Songwünsche, der Chip schaltet zwischen beiden um. */
enum class RequestSort {
    /** Meistgewünschte zuerst. */
    FREQUENCY,

    /** Zuletzt gewünschte zuerst. */
    DATE,
}

data class ModeratorRequestsUiState(
    /** Alle gewünschten Titel, meistgewünschte zuerst wie vom Repository geliefert. Angezeigt wird [visibleTracks]. */
    val tracks: List<RequestedTrack> = emptyList(),
    val sort: RequestSort = RequestSort.FREQUENCY,
    /** Wie viele Einträge sichtbar sind, „Mehr anzeigen“ erhöht um [PAGE_SIZE]. Bleibt beim Umsortieren gleich. */
    val visibleCount: Int = PAGE_SIZE,
    /** Alle Vorschläge, neueste zuerst. Angezeigt wird [visibleSuggestions]. */
    val suggestions: List<SongSuggestion> = emptyList(),
    /** Wie viele Vorschläge sichtbar sind, „Mehr anzeigen“ erhöht um [PAGE_SIZE]. */
    val visibleSuggestionCount: Int = PAGE_SIZE,
    /** IDs der weggewischten Vorschläge, sie werden nicht mehr angezeigt, auch während sie gelöscht werden. */
    val removedSuggestionIds: Set<String> = emptySet(),
    /** Zuletzt weggewischter, noch nicht gelöschter Vorschlag. „Rückgängig“ holt ihn zurück. */
    val pendingRemovalId: String? = null,
    /** Vorschlag, dessen Löschen fehlgeschlagen ist. Die Snackbar bietet dann „Erneut versuchen“ statt „Rückgängig“ an. */
    val failedSuggestionId: String? = null,
    /** Einmalige Rückmeldung als Snackbar, `null` wenn keine ansteht. */
    @StringRes val message: Int? = null,
) {
    /** Die ersten [visibleCount] Titel in der gewählten Sortierung. Platz 1 ist der erste Eintrag. */
    val visibleTracks: List<RequestedTrack>
        get() =
            when (sort) {
                RequestSort.FREQUENCY -> tracks
                RequestSort.DATE -> tracks.sortedByDescending { it.lastRequestedAt }
            }.take(visibleCount)

    /** Ob es noch nicht angezeigte Titel gibt. Sonst verschwindet „Mehr anzeigen“. */
    val hasMore: Boolean get() = tracks.size > visibleCount

    private val remainingSuggestions: List<SongSuggestion> get() = suggestions.filter { it.id !in removedSuggestionIds }

    val visibleSuggestions: List<SongSuggestion> get() = remainingSuggestions.take(visibleSuggestionCount)

    /** Ob es noch nicht angezeigte Vorschläge gibt. Sonst verschwindet „Mehr anzeigen“ unter den Vorschlägen. */
    val hasMoreSuggestions: Boolean get() = remainingSuggestions.size > visibleSuggestionCount

    /** Ob nach dem Wegwischen noch Vorschläge übrig sind. Sonst zeigt der Screen den Leertext. */
    val hasSuggestions: Boolean get() = remainingSuggestions.isNotEmpty()

    companion object {
        const val PAGE_SIZE = 5
    }
}
