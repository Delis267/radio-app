package com.iu.radio_app.ui.moderator.profile

import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import kotlin.math.roundToInt

/** Reihenfolge der Kommentare, der Datum-Button schaltet zwischen beiden um. */
enum class CommentOrder {
    NEWEST_FIRST,
    OLDEST_FIRST,
}

data class ModeratorProfileUiState(
    /** `false`, bis Bewertungen und Kommentare das erste Mal geladen sind. Der Screen zeigt bis dahin nichts. */
    val loaded: Boolean = false,
    val summary: RatingSummary = RatingSummary(emptyMap()),
    /** Bewertungen mit Kommentar, unsortiert. Angezeigt wird [sortedComments]. */
    val comments: List<Rating> = emptyList(),
    val order: CommentOrder = CommentOrder.NEWEST_FIRST,
) {
    /** Ohne Bewertung blendet der Screen den Kopf aus und zeigt nur einen Hinweis. */
    val hasRatings: Boolean get() = summary.count > 0

    val sortedComments: List<Rating>
        get() =
            when (order) {
                CommentOrder.NEWEST_FIRST -> comments.sortedByDescending { it.createdAt }
                CommentOrder.OLDEST_FIRST -> comments.sortedBy { it.createdAt }
            }

    /** Anteil der Bewertungen mit [stars] Sternen in ganzen Prozent, 0 ohne Bewertungen. */
    fun percentOf(stars: Int): Int {
        val count = summary.count
        if (count == 0) return 0
        return ((summary.countByStars[stars] ?: 0) * 100.0 / count).roundToInt()
    }
}
