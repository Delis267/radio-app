package com.iu.radio_app.data.songrequest

import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.iu.radio_app.data.coroutines.ApplicationScope
import com.iu.radio_app.data.notification.NotificationSettingsRepository
import com.iu.radio_app.data.notification.UpNextNotifier
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.model.SongRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Der Ablauf rund um eigene Songwünsche an einer Stelle (ADR 011), unabhängig davon, wo die Wünsche liegen:
 *
 * - Kommt ein gewünschter Titel als Nächstes, meldet er das einen Titel vorher über [upcoming], damit man das Radio einschalten kann.
 *   Ist die App nicht offen und die Benachrichtigung eingeschaltet, zusätzlich über [UpNextNotifier].
 * - Läuft der Titel, markiert er den Wunsch als gespielt (vorerst nur Log, siehe [SongRequestRepository.markPlayed]).
 *
 * Läuft nur, solange der Prozess der App lebt. Ist die App beendet, kommt keine Benachrichtigung.
 */
@Singleton
class SongRequestWatcher(
    radio: RadioRepository,
    private val songRequests: SongRequestRepository,
    private val settings: NotificationSettingsRepository,
    private val notifier: UpNextNotifier,
    scope: CoroutineScope,
    private val isAppInForeground: () -> Boolean,
) {
    @Inject
    constructor(
        radio: RadioRepository,
        songRequests: SongRequestRepository,
        settings: NotificationSettingsRepository,
        notifier: UpNextNotifier,
        @ApplicationScope scope: CoroutineScope,
    ) : this(
        radio,
        songRequests,
        settings,
        notifier,
        scope,
        { ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) },
    )

    /** Wünsche, die schon angekündigt sind. Beide Coroutines unten greifen darauf zu. */
    private val announced = ConcurrentHashMap.newKeySet<String>()

    private val upcomingRequests = MutableSharedFlow<SongRequest>(extraBufferCapacity = BUFFER)

    /** Eigene Wünsche, deren Titel als Nächstes läuft. Jeder Wunsch kommt höchstens einmal. */
    val upcoming: SharedFlow<SongRequest> = upcomingRequests.asSharedFlow()

    init {
        // Auch ein neuer Wunsch löst das aus: Läuft sein Titel direkt als Nächstes, wird er sofort angekündigt
        scope.launch {
            combine(radio.upNext.filterNotNull(), songRequests.openRequests) { next, open -> open.filter { it.isFulfilledBy(next) } }
                .collect { due -> due.filter { announced.add(it.id) }.forEach { announce(it) } }
        }
        scope.launch {
            radio.nowPlaying.filterNotNull().collect { playing ->
                songRequests.openRequests.first().filter { it.isFulfilledBy(playing) }.forEach {
                    songRequests.markPlayed(it.id)
                    announced.remove(it.id)
                }
            }
        }
    }

    private suspend fun announce(request: SongRequest) {
        Log.i(TAG, "Wunsch ${request.id} (${request.track.title}) kommt als Nächstes")
        upcomingRequests.tryEmit(request)
        when {
            !settings.notifyWhenRequestUpNext.first() -> Log.d(TAG, "Benachrichtigung ist aus")
            isAppInForeground() -> Log.d(TAG, "App ist offen, Banner statt Benachrichtigung")
            else -> notifier.notify(request)
        }
    }

    private companion object {
        // Höchstens 23 Zeichen, sonst kürzt Android den Tag unter API 26
        const val TAG = "SongRequestWatcher"
        const val BUFFER = 16
    }
}
