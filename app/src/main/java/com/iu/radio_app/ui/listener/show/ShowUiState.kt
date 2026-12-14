package com.iu.radio_app.ui.listener.show

import androidx.annotation.StringRes
import com.iu.radio_app.model.PlayedTrack
import com.iu.radio_app.model.Show

data class ShowUiState(
    /** Laufende Sendung, `null` außerhalb des Programms. */
    val show: Show? = null,
    /** Bisher gespielte Titel der Sendung in Sendereihenfolge, der zuletzt gespielte am Ende. */
    val playlist: List<PlayedTrack> = emptyList(),
    /** Gewählte Sterne, vorbelegt mit der gespeicherten eigenen Bewertung. `null`, solange keine gewählt ist. */
    val rating: Int? = null,
    /** Ob die Bewertung gerade gespeichert wird. */
    val sending: Boolean = false,
    /** Einmalige Rückmeldung als Snackbar, `null` wenn keine ansteht. */
    @StringRes val message: Int? = null,
) {
    /** Bewerten geht nur mit laufender Sendung und gewählten Sternen, nicht während gespeichert wird. */
    val canSubmit: Boolean get() = show != null && rating != null && !sending
}
