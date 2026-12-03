package com.iu.radio_app.model

import kotlin.time.Instant

/** Vorschlag für einen Titel, der nicht im Katalog des Senders ist, z. B. „Interpret, Songtitel“. */
data class SongSuggestion(
    val id: String,
    val text: String,
    val createdAt: Instant,
)
