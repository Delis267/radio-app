
package com.iu.radio_app.ui.moderator.shows

import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.Show

data class ModeratorShowItem(
    val show: Show,
    val summary: RatingSummary,
)

enum class ShowSort {
    VOTES,
    RATING,
}

data class ModeratorShowsUiState(
    val shows: List<ModeratorShowItem> = emptyList(),
    val sort: ShowSort = ShowSort.RATING,
) {
    val sortedShows: List<ModeratorShowItem>
        get() = when (sort) {
            ShowSort.VOTES -> shows.sortedWith(
                compareByDescending<ModeratorShowItem> { it.summary.count }
                    .thenByDescending { it.summary.average ?: -1.0 }
                    .thenBy { it.show.title },
            )

            ShowSort.RATING -> shows.sortedWith(
                compareByDescending<ModeratorShowItem> {
                    it.summary.average ?: -1.0
                }
                    .thenByDescending { it.summary.count }
                    .thenBy { it.show.title },
            )
        }

    val topRated: ModeratorShowItem?
        get() = shows
            .filter { it.summary.count > 0 }
            .maxWithOrNull(
                compareBy<ModeratorShowItem> {
                    it.summary.average ?: -1.0
                }
                    .thenBy { it.summary.count },
            )
}
