package com.iu.radio_app.ui.listener.songrequest

import androidx.annotation.StringRes
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.Track

data class SongRequestUiState(
    val query: String = "",
    /** Treffer der Suche, `null` bis zum ersten Ergebnis. Während eine neue Suche läuft, bleiben die alten Treffer stehen. */
    val searchResults: List<Track>? = null,
    val openRequests: List<SongRequest> = emptyList(),
    val suggestion: String = "",
    val suggestionExpanded: Boolean = false,
    /** Ob man benachrichtigt wird, wenn ein eigener Wunsch als Nächstes läuft, also einen Titel vorher. */
    val notifyWhenUpNext: Boolean = false,
    /** Gerade abgeschickter Wunsch, solange die Bestätigung statt Start- oder Suchansicht zu sehen ist. */
    val submittedTrack: Track? = null,
    /** Einmalige Rückmeldung, der Screen zeigt sie an und meldet `onMessageShown`. */
    @StringRes val message: Int? = null,
) {
    /** Suchansicht statt Startansicht, sobald genug Zeichen eingegeben sind. */
    val isSearching: Boolean get() = query.trim().length >= MIN_QUERY_LENGTH

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}
