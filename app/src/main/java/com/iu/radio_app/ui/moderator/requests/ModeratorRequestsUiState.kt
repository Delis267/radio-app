package com.iu.radio_app.ui.moderator.requests

import com.iu.radio_app.model.RequestedTrack

/** Sortierung der Songwünsche, der Chip schaltet zwischen beiden um. */
enum class RequestSort {
    /** Meistgewünschte zuerst. */
    FREQUENCY,

    /** Zuletzt gewünschte zuerst. */
    DATE,
}

data class ModeratorRequestsUiState(
    /** Alle gewünschten Titel, unsortiert. Angezeigt wird [visibleTracks]. */
    val tracks: List<RequestedTrack> = emptyList(),
    val sort: RequestSort = RequestSort.FREQUENCY,
    /** Wie viele Einträge sichtbar sind, „Mehr anzeigen“ erhöht um [PAGE_SIZE]. Bleibt beim Umsortieren gleich. */
    val visibleCount: Int = PAGE_SIZE,
) {
    /** Die ersten [visibleCount] Titel in der gewählten Sortierung. Platz 1 ist der erste Eintrag. */
    val visibleTracks: List<RequestedTrack>
        get() =
            when (sort) {
                RequestSort.FREQUENCY -> tracks.sortedWith(compareByDescending<RequestedTrack> { it.requestCount }.thenByDescending { it.lastRequestedAt })
                RequestSort.DATE -> tracks.sortedByDescending { it.lastRequestedAt }
            }.take(visibleCount)

    /** Ob es noch nicht angezeigte Titel gibt. Sonst verschwindet „Mehr anzeigen“. */
    val hasMore: Boolean get() = tracks.size > visibleCount

    companion object {
        const val PAGE_SIZE = 5
    }
}
