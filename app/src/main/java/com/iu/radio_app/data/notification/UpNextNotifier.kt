package com.iu.radio_app.data.notification

import com.iu.radio_app.model.SongRequest

/**
 * Out-Port: meldet der Person, dass ihr Songwunsch als Nächstes läuft.
 * Heute löst `SongRequestWatcher` das aus, später eine Push-Nachricht per FCM (ADR 011). Das Zeigen bleibt dasselbe.
 */
fun interface UpNextNotifier {
    fun notify(request: SongRequest)
}
