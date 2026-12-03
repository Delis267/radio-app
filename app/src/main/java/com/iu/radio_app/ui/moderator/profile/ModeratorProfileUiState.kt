package com.iu.radio_app.ui.moderator.profile

import com.iu.radio_app.model.ModerationSummary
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
    /** Letzte KI-Zusammenfassung der Kommentare, `null` solange keine erstellt wurde. */
    val aiSummary: ModerationSummary? = null,
    /** Zusammenfassung wird gerade erstellt, die Karte zeigt so lange einen Ladekreis. */
    val summarizing: Boolean = false,
    /** Letzter Versuch ist gescheitert, die Karte zeigt einen Hinweis und einen Button für einen neuen Versuch. */
    val summaryFailed: Boolean = false,
) {
    /** Ohne Bewertung blendet der Screen den Kopf aus und zeigt nur einen Hinweis. */
    val hasRatings: Boolean get() = summary.count > 0

    /** Die Karte mit der KI-Zusammenfassung gibt es erst ab [MIN_COMMENTS_FOR_SUMMARY] Kommentaren. */
    val showSummaryCard: Boolean get() = comments.size >= MIN_COMMENTS_FOR_SUMMARY

    /** Neu zusammenfassen geht nur, wenn seit der letzten Zusammenfassung neue Kommentare dazugekommen sind. */
    val canSummarize: Boolean
        get() {
            if (!showSummaryCard || summarizing) return false
            val last = aiSummary ?: return true
            return comments.any { it.createdAt > last.newestCommentAt }
        }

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

    companion object {
        const val MIN_COMMENTS_FOR_SUMMARY = 3
    }
}
