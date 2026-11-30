package com.iu.radio_app.data.songrequest

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNull
import com.iu.radio_app.data.radio.SimulatedStation
import com.iu.radio_app.model.SongRequest
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Prüft den Aufbau der Firestore-Dokumente ohne Firebase (ADR 006). Die Firestore-Aufrufe selbst werden von Hand geprüft. */
class SongRequestDocumentTest {
    private val catalog = SimulatedStation.CATALOG
    private val createdAt = Instant.parse("2026-11-30T10:00:00Z")

    @Test
    fun `Dokument-ID ist je Person und Titel fest`() {
        assertThat(SongRequestDocument.id("uid1", "billie-jean")).isEqualTo("uid1_billie-jean")
        assertThat(SongRequestDocument.id("uid2", "billie-jean")).isNotEqualTo(SongRequestDocument.id("uid1", "billie-jean"))
    }

    @Test
    fun `geschriebene Felder werden wieder zum offenen Wunsch`() {
        val fields = SongRequestDocument.fields("uid1", "billie-jean")

        val request = SongRequestDocument.toSongRequest("uid1_billie-jean", fields, createdAt, catalog)

        assertThat(request).isEqualTo(
            SongRequest("uid1_billie-jean", catalog.first { it.id == "billie-jean" }, createdAt, SongRequest.Status.OPEN),
        )
    }

    @Test
    fun `unbekannter Titel, fehlende Felder und fehlende Zeit werden uebersprungen`() {
        val valid = SongRequestDocument.fields("uid1", "billie-jean")

        assertThat(SongRequestDocument.toSongRequest("x", SongRequestDocument.fields("uid1", "gibt-es-nicht"), createdAt, catalog)).isNull()
        assertThat(SongRequestDocument.toSongRequest("x", valid - SongRequestDocument.TRACK_ID, createdAt, catalog)).isNull()
        assertThat(SongRequestDocument.toSongRequest("x", valid, createdAt = null, catalog = catalog)).isNull()
    }

    @Test
    fun `gewuenschte Titel zaehlen Wuensche aller Personen, meistgewuenschte zuerst`() {
        fun request(
            user: String,
            trackId: String,
            minutesAgo: Int,
        ) = SongRequestDocument.toSongRequest(
            SongRequestDocument.id(user, trackId),
            SongRequestDocument.fields(user, trackId),
            createdAt - minutesAgo.minutes,
            catalog,
        )!!

        val tracks =
            SongRequestDocument.requestedTracks(
                listOf(request("a", "bad-guy", 5), request("b", "bad-guy", 1), request("a", "atemlos", 0), request("c", "auf-uns", 3)),
            )

        assertThat(tracks.map { it.track.id }).containsExactly("bad-guy", "atemlos", "auf-uns")
        assertThat(tracks.first().requestCount).isEqualTo(2)
        assertThat(tracks.first().lastRequestedAt).isEqualTo(createdAt - 1.minutes)
    }
}
