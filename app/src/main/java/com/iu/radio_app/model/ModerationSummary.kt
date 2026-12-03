package com.iu.radio_app.model

import kotlin.time.Instant

/** KI-Zusammenfassung der Kommentare zu einer Moderation, mit dem neuesten Kommentar, der darin eingeflossen ist. */
data class ModerationSummary(
    val text: String,
    val newestCommentAt: Instant,
)
