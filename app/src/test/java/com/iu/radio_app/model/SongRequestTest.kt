package com.iu.radio_app.model

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Wann ein Wunsch als gespielt gilt (ADR 011). */
class SongRequestTest {
    private val wished = Track("billie-jean", "Billie Jean", "Michael Jackson", "Thriller", 1982, coverUrl = null)
    private val other = Track("bad-guy", "bad guy", "Billie Eilish", null, 2019, coverUrl = null)
    private val requestedAt = Instant.parse("2026-11-29T10:00:00Z")
    private val request = SongRequest("request-1", wished, requestedAt, SongRequest.Status.OPEN)

    @Test
    fun `Titel laeuft nach dem Wunsch und erfuellt ihn`() {
        assertThat(request.isFulfilledBy(PlayedTrack(wished, requestedAt + 1.minutes))).isTrue()
    }

    @Test
    fun `Titel lief schon, als er gewuenscht wurde, und zaehlt nicht`() {
        assertThat(request.isFulfilledBy(PlayedTrack(wished, requestedAt - 1.minutes))).isFalse()
    }

    @Test
    fun `anderer Titel erfuellt den Wunsch nicht`() {
        assertThat(request.isFulfilledBy(PlayedTrack(other, requestedAt + 1.minutes))).isFalse()
    }

    @Test
    fun `gespielter Wunsch wird nicht noch einmal erfuellt`() {
        val played = request.markedPlayed()

        assertThat(played.status).isEqualTo(SongRequest.Status.PLAYED)
        assertThat(played.isFulfilledBy(PlayedTrack(wished, requestedAt + 5.minutes))).isFalse()
    }
}
