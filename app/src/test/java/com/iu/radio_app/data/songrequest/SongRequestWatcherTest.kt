package com.iu.radio_app.data.songrequest

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import com.iu.radio_app.data.notification.StubNotificationSettingsRepository
import com.iu.radio_app.data.radio.SimulatedStation.Companion.CATALOG
import com.iu.radio_app.data.radio.SimulatedStation.Companion.INTERVAL
import com.iu.radio_app.data.radio.runningStation
import com.iu.radio_app.data.radio.testClock
import com.iu.radio_app.model.SongRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Beim Start läuft CATALOG[0], als Nächstes kommt CATALOG[1], jedes Intervall rückt der Sender einen Titel weiter. */
class SongRequestWatcherTest {
    private val notifications = StubNotificationSettingsRepository()
    private val shown = mutableListOf<SongRequest>()
    private val announced = mutableListOf<SongRequest>()
    private var appInForeground = false
    private lateinit var songRequests: StubSongRequestRepository

    private fun TestScope.startWatcher() {
        val radio = runningStation()
        songRequests = StubSongRequestRepository(radio, testClock(testScheduler))
        val watcher = SongRequestWatcher(radio, songRequests, notifications, { shown += it }, backgroundScope) { appInForeground }
        backgroundScope.launch { watcher.upcoming.collect { announced += it } }
        runCurrent()
    }

    @Test
    fun `meldet den Wunsch einen Titel bevor er laeuft`() =
        runTest {
            startWatcher()
            songRequests.request(CATALOG[2].id).getOrThrow()
            runCurrent()
            assertThat(announced).isEmpty()

            advanceTimeBy(INTERVAL)
            runCurrent() // CATALOG[1] läuft, CATALOG[2] kommt als Nächstes

            assertThat(announced.map { it.track }).containsExactly(CATALOG[2])
            assertThat(songRequests.openRequests.first().map { it.track }).containsExactly(CATALOG[2])
        }

    @Test
    fun `kommt der Titel direkt als Naechstes, wird sofort gemeldet`() =
        runTest {
            startWatcher()

            songRequests.request(CATALOG[1].id).getOrThrow()
            runCurrent()

            assertThat(announced.map { it.track }).containsExactly(CATALOG[1])
        }

    @Test
    fun `jeder Wunsch wird nur einmal gemeldet`() =
        runTest {
            startWatcher()
            songRequests.request(CATALOG[1].id).getOrThrow()
            runCurrent()

            songRequests.request(CATALOG[5].id).getOrThrow()
            runCurrent()

            assertThat(announced.map { it.track }).containsExactly(CATALOG[1])
        }

    // TODO: Mit dem Aktivieren von markPlayed wieder isEmpty() erwarten
    @Test
    fun `laeuft der Titel, bleibt der Wunsch vorerst offen`() =
        runTest {
            startWatcher()
            songRequests.request(CATALOG[1].id).getOrThrow()

            advanceTimeBy(INTERVAL)
            runCurrent()

            assertThat(songRequests.openRequests.first().map { it.track }).containsExactly(CATALOG[1])
        }

    @Test
    fun `Benachrichtigung nur, wenn eingeschaltet und die App nicht offen ist`() =
        runTest {
            startWatcher()
            songRequests.request(CATALOG[1].id).getOrThrow()
            runCurrent()
            assertThat(shown).isEmpty() // ausgeschaltet

            notifications.setNotifyWhenRequestUpNext(true)
            appInForeground = true
            songRequests.request(CATALOG[2].id).getOrThrow()
            advanceTimeBy(INTERVAL)
            runCurrent()
            assertThat(shown).isEmpty() // App offen, Banner statt Benachrichtigung

            appInForeground = false
            songRequests.request(CATALOG[3].id).getOrThrow()
            advanceTimeBy(INTERVAL)
            runCurrent()
            assertThat(shown.map { it.track }).containsExactly(CATALOG[3])
        }
}
