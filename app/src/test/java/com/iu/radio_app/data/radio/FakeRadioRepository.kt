package com.iu.radio_app.data.radio

import com.iu.radio_app.model.Show
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Fake für die UI-Seite (ADR 006). Katalog, Moderationen und Playlists kommen vom stillstehenden Sender,
 * die laufende Sendung ([current]) und das Programm ([program]) setzt der Test selbst.
 * [showsOf] liefert die Sendungen aus [program] mit passender Moderation.
 */
class FakeRadioRepository(
    current: Show? = stoppedStation().currentShow.value,
    program: List<Show> = emptyList(),
) : RadioRepository by stoppedStation() {
    val current = MutableStateFlow(current)
    val program = MutableStateFlow(program)

    override val currentShow: Flow<Show?> = this.current

    override fun showsOf(hostId: String): Flow<List<Show>> = program.map { shows -> shows.filter { it.host.id == hostId } }
}
