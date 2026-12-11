package com.iu.radio_app.ui.moderator.live

import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Show

data class ModeratorLiveUiState(
    /** Die aktuell laufende Sendung, `null` falls keine Sendung geladen ist. */
    val show: Show? = null,
    /** Zusammenfassung der Bewertungen für die aktuelle Sendung/Playlist. */
    val showRatingSummary: RatingSummary? = null,
    /** Zusammenfassung der Bewertungen für die Moderation. */
    val hostRatingSummary: RatingSummary? = null,
    /** Die am häufigsten gewünschten Titel (Top 3). */
    val topRequests: List<RequestedTrack> = emptyList(),
)
