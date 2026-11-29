package com.iu.radio_app.data.notification

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Hält die Einstellung nur im Speicher (ADR 003). Nach einem Neustart der App ist sie wieder aus. */
@Singleton
class StubNotificationSettingsRepository
    @Inject
    constructor() : NotificationSettingsRepository {
        private val notify = MutableStateFlow(false)

        override val notifyWhenRequestUpNext: StateFlow<Boolean> = notify

        override suspend fun setNotifyWhenRequestUpNext(enabled: Boolean) {
            Log.i(TAG, "Benachrichtigung vor gewünschtem Song: ${if (enabled) "an" else "aus"}")
            notify.value = enabled
        }

        private companion object {
            // Höchstens 23 Zeichen, sonst kürzt Android den Tag unter API 26
            const val TAG = "StubNotifications"
        }
    }
