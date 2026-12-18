package com.iu.radio_app.ui.listener.requestupnext

import com.iu.radio_app.model.Track

/** Banner „Dein Songwunsch kommt als Nächstes“. */
data class RequestUpNextUiState(
    /** Eigener gewünschter Titel, der als Nächstes läuft. `null`, wenn kein Banner zu sehen ist. */
    val track: Track? = null,
)
