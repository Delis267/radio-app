package com.iu.radio_app.ui.moderator.live

import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Show

data class ModeratorLiveUiState(
    /** Die laufende Sendung des Senders, egal wer sie moderiert. `null` außerhalb des Programms. */
    val show: Show? = null,
    /** Bewertungen aller eigenen Sendungen der angemeldeten Person zusammen. */
    val showsRatingSummary: RatingSummary = RatingSummary.EMPTY,
    /** Bewertungen der eigenen Moderation. */
    val hostRatingSummary: RatingSummary = RatingSummary.EMPTY,
    /** Die meistgewünschten Titel, höchstens [TOP_REQUESTS]. */
    val topRequests: List<RequestedTrack> = emptyList(),
) {
    companion object {
        const val TOP_REQUESTS = 3
    }
}
