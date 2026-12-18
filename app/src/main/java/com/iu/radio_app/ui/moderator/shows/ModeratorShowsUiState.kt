package com.iu.radio_app.ui.moderator.shows

import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.Show

/** Eine Sendung mit ihren Bewertungen. */
data class ModeratorShowItem(
    val show: Show,
    val summary: RatingSummary,
)

/** Sortierung der Sendungen, der Chip schaltet zwischen beiden um. */
enum class ShowSort {
    /** Meiste Stimmen zuerst. */
    VOTES,

    /** Bester Durchschnitt zuerst. */
    RATING,
}

data class ModeratorShowsUiState(
    /** Alle Sendungen der angemeldeten Moderation. Angezeigt wird [sortedShows]. */
    val shows: List<ModeratorShowItem> = emptyList(),
    val sort: ShowSort = ShowSort.RATING,
) {
    /** [shows] in der gewählten Sortierung. Bei Gleichstand entscheidet das andere Kriterium, danach der Titel. */
    val sortedShows: List<ModeratorShowItem>
        get() =
            shows.sortedWith(
                when (sort) {
                    ShowSort.VOTES -> compareByDescending<ModeratorShowItem> { it.summary.count }.thenByDescending { it.averageOrNone }
                    ShowSort.RATING -> compareByDescending<ModeratorShowItem> { it.averageOrNone }.thenByDescending { it.summary.count }
                }.thenBy { it.show.title },
            )

    /** Beliebteste Sendung für den Kopfbereich: bester Durchschnitt, bei Gleichstand mehr Stimmen. `null`, solange keine bewertet ist. */
    val topRated: ModeratorShowItem?
        get() =
            shows
                .filter { it.summary.count > 0 }
                .maxWithOrNull(compareBy<ModeratorShowItem> { it.averageOrNone }.thenBy { it.summary.count })

    private val ModeratorShowItem.averageOrNone: Double get() = summary.average ?: NO_AVERAGE

    private companion object {
        /** Unbewertete Sendungen stehen beim Sortieren nach Durchschnitt hinten. */
        const val NO_AVERAGE = -1.0
    }
}
