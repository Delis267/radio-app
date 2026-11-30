package com.iu.radio_app.data.songrequest

import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.SongSuggestion
import kotlinx.coroutines.flow.Flow

interface SongRequestRepository {
    /** Wünscht einen Titel aus dem Katalog des Senders (`RadioRepository.catalog`). */
    suspend fun request(trackId: String): Result<SongRequest>

    /** Vorschlag für einen Titel, der nicht im Katalog ist, z. B. „Interpret, Songtitel“, höchstens [MAX_SUGGESTION_LENGTH] Zeichen. */
    suspend fun suggest(artistAndTitle: String): Result<Unit>

    /** Offene Wünsche der angemeldeten Person, neueste zuerst. */
    val openRequests: Flow<List<SongRequest>>

    /** Alle Titel mit offenen Wünschen, meistgewünschte zuerst. */
    val requestedTracks: Flow<List<RequestedTrack>>

    /** Alle Vorschläge aller Personen, neueste zuerst. Für die Ansicht der Moderation. */
    val allSuggestions: Flow<List<SongSuggestion>>

    /**
     * Markiert einen Wunsch als gespielt, danach ist er nicht mehr offen. Firestore löscht ihn stattdessen (ADR 011).
     * Vorerst schreiben beide Implementierungen nur ins Log, siehe TODO dort.
     */
    suspend fun markPlayed(requestId: String)

    companion object {
        /** Höchstlänge eines Vorschlags. Dieselbe Grenze prüft `firestore.rules`, bei Änderung beide anpassen. */
        const val MAX_SUGGESTION_LENGTH = 80
    }
}

/** Der Titel ist bereits als offener Wunsch der angemeldeten Person vorhanden. */
class AlreadyRequestedException : Exception("Track already requested")
