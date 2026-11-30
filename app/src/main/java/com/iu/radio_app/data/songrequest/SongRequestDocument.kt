package com.iu.radio_app.data.songrequest

import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.SongSuggestion
import com.iu.radio_app.model.Track
import kotlin.time.Instant

/**
 * Aufbau der Dokumente in `songRequests` (ADR 011), ohne Firebase und damit ohne Gerät testbar.
 * Ein Dokument ist ein offener Wunsch. Gespielte Wünsche löscht die App der wünschenden Person.
 * Muss zu `firestore.rules` passen.
 */
object SongRequestDocument {
    const val COLLECTION = "songRequests"

    const val USER_ID = "userId"
    const val TRACK_ID = "trackId"
    const val CREATED_AT = "createdAt"

    /** Feste ID je Person und Titel: Mehr als ein offener Wunsch für denselben Titel ist so nicht möglich. */
    fun id(
        userId: String,
        trackId: String,
    ): String = "${userId}_$trackId"

    /** Felder zum Schreiben, ohne [CREATED_AT]: den setzt das Repository als Zeitstempel des Servers. */
    fun fields(
        userId: String,
        trackId: String,
    ): Map<String, Any?> = mapOf(USER_ID to userId, TRACK_ID to trackId)

    /** Liest einen Wunsch, `null` bei Titel außerhalb von [catalog] oder fehlenden Feldern (ADR 011: überspringen). */
    fun toSongRequest(
        id: String,
        fields: Map<String, Any?>,
        createdAt: Instant?,
        catalog: List<Track>,
    ): SongRequest? {
        val trackId = fields[TRACK_ID] as? String ?: return null
        val track = catalog.find { it.id == trackId } ?: return null
        return SongRequest(id, track, createdAt ?: return null, SongRequest.Status.OPEN)
    }

    /** Fasst Wünsche je Titel zusammen, meistgewünschte zuerst, bei Gleichstand der zuletzt gewünschte. */
    fun requestedTracks(requests: List<SongRequest>): List<RequestedTrack> =
        requests
            .groupBy { it.track.id }
            .values
            .map { group -> RequestedTrack(group.first().track, group.size, group.maxOf { it.requestedAt }) }
            .sortedWith(compareByDescending<RequestedTrack> { it.requestCount }.thenByDescending { it.lastRequestedAt })
}

/** Aufbau der Dokumente in `songSuggestions`: Vorschläge für Titel, die nicht im Katalog sind. Muss zu `firestore.rules` passen. */
object SongSuggestionDocument {
    const val COLLECTION = "songSuggestions"

    const val USER_ID = "userId"
    const val TEXT = "text"
    const val CREATED_AT = "createdAt"

    /** Gleiche Grenze in firestore.rules, bei Änderung beide anpassen. */
    const val MAX_LENGTH = 500

    /** Felder zum Schreiben, ohne [CREATED_AT]: den setzt das Repository als Zeitstempel des Servers. */
    fun fields(
        userId: String,
        text: String,
    ): Map<String, Any?> = mapOf(USER_ID to userId, TEXT to text)

    /** Liest einen Vorschlag, `null` bei fehlendem Text oder Zeitstempel (ADR 011: überspringen). */
    fun toSuggestion(
        id: String,
        fields: Map<String, Any?>,
        createdAt: Instant?,
    ): SongSuggestion? {
        val text = fields[TEXT] as? String ?: return null
        return SongSuggestion(id, text, createdAt ?: return null)
    }
}
