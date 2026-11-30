package com.iu.radio_app.data.songrequest

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.iu.radio_app.model.SongSuggestion
import org.junit.Test
import kotlin.time.Instant

/** Prüft das Lesen von Vorschlägen ohne Firebase (ADR 006). */
class SongSuggestionDocumentTest {
    private val createdAt = Instant.parse("2026-11-30T10:00:00Z")

    @Test
    fun `geschriebene Felder werden wieder zum selben Vorschlag`() {
        val fields = SongSuggestionDocument.fields("uid1", "Nena, Leuchtturm")

        assertThat(SongSuggestionDocument.toSuggestion("abc", fields, createdAt))
            .isEqualTo(SongSuggestion("abc", "Nena, Leuchtturm", createdAt))
    }

    @Test
    fun `fehlender Text oder Zeitstempel wird uebersprungen`() {
        assertThat(SongSuggestionDocument.toSuggestion("abc", mapOf("userId" to "uid1"), createdAt)).isNull()
        assertThat(SongSuggestionDocument.toSuggestion("abc", SongSuggestionDocument.fields("uid1", "x"), null)).isNull()
    }
}
