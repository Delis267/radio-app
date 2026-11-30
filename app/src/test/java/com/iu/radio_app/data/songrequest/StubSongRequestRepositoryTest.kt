package com.iu.radio_app.data.songrequest

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import com.iu.radio_app.data.radio.stoppedStation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class StubSongRequestRepositoryTest {
    // Sender steht still, ob ein Wunsch gespielt ist, prüft SongRequestWatcherTest
    private val repository = StubSongRequestRepository(stoppedStation())

    @Test
    fun `Wunsch erscheint in offenen Wuenschen, neueste zuerst`() =
        runTest {
            repository.request("billie-jean").getOrThrow()
            repository.request("bad-guy").getOrThrow()

            val open = repository.openRequests.first()
            assertThat(open.map { it.track.id }).containsExactly("bad-guy", "billie-jean")
            assertThat(repository.requestedTracks.first().map { it.requestCount }).containsExactly(1, 1)
        }

    @Test
    fun `erneuter Wunsch fuer offenen Titel wird abgelehnt`() =
        runTest {
            repository.request("billie-jean").getOrThrow()

            val result = repository.request("billie-jean")

            assertThat(result.exceptionOrNull()).isNotNull().isInstanceOf<AlreadyRequestedException>()
            assertThat(repository.openRequests.first().size).isEqualTo(1)
        }

    @Test
    fun `Vorschlaege erscheinen neueste zuerst`() =
        runTest {
            repository.suggest("Nena, Leuchtturm").getOrThrow()
            repository.suggest("  Billie Eilish, Bad Guy  ").getOrThrow()

            assertThat(repository.allSuggestions.first().map { it.text }).containsExactly("Billie Eilish, Bad Guy", "Nena, Leuchtturm")
        }

    @Test
    fun `unbekannter Titel und leerer Vorschlag schlagen fehl`() =
        runTest {
            assertThat(repository.request("unbekannt").isFailure).isTrue()
            assertThat(repository.suggest("   ").isFailure).isTrue()
            assertThat(repository.suggest("Nena, Leuchtturm").isSuccess).isTrue()
        }

    @Test
    fun `gespielter Wunsch ist nicht mehr offen und zaehlt nicht mehr`() =
        runTest {
            val wish = repository.request("dont-stop-me-now").getOrThrow()
            repository.request("bad-guy").getOrThrow()

            repository.markPlayed(wish.id)

            assertThat(repository.openRequests.first().map { it.track.id }).containsExactly("bad-guy")
            assertThat(repository.requestedTracks.first().map { it.track.id }).containsExactly("bad-guy")
        }

    @Test
    fun `nach dem Spielen kann man sich den Titel erneut wuenschen`() =
        runTest {
            val wish = repository.request("dont-stop-me-now").getOrThrow()

            repository.markPlayed(wish.id)

            assertThat(repository.request("dont-stop-me-now").isSuccess).isTrue()
        }
}
