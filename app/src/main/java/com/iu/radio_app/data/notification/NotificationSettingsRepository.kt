package com.iu.radio_app.data.notification

import kotlinx.coroutines.flow.Flow

/** Einstellung zur Benachrichtigung. Wann sie erscheint, entscheidet `SongRequestWatcher`. */
interface NotificationSettingsRepository {
    /** Benachrichtigen, wenn ein eigener Songwunsch als Nächstes läuft. */
    val notifyWhenRequestUpNext: Flow<Boolean>

    suspend fun setNotifyWhenRequestUpNext(enabled: Boolean)
}
