package com.iu.radio_app.model

import kotlin.time.Instant

data class SongRequest(
    val id: String,
    val track: Track,
    val requestedAt: Instant,
    val status: Status,
) {
    /**
     * Ob [played] diesen Wunsch erfüllt: Der Wunsch ist offen, und sein Titel lief nach dem Wunsch (ADR 011).
     * Läuft der Titel gerade, während man ihn sich wünscht, zählt erst das nächste Mal.
     */
    fun isFulfilledBy(played: PlayedTrack): Boolean =
        status == Status.OPEN && played.track.id == track.id && played.startedAt > requestedAt

    /** Derselbe Wunsch, als gespielt markiert. */
    fun markedPlayed(): SongRequest = copy(status = Status.PLAYED)

    enum class Status {
        OPEN,
        PLAYED,
    }
}

/** Ein Titel mit der Anzahl offener Wünsche dafür. */
data class RequestedTrack(
    val track: Track,
    val requestCount: Int,
    val lastRequestedAt: Instant,
)
