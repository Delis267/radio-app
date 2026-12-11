@file:OptIn(ExperimentalCoroutinesApi::class)

package com.iu.radio_app.ui.moderator.live

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.data.rating.StubRatingRepository
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.PlayedTrack
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Show
import com.iu.radio_app.model.SongRequest
import com.iu.radio_app.model.Track
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

class ModeratorLiveViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val radioRepo = FakeRadioRepository()
    private val ratingRepo = StubRatingRepository()
    private val songRequestRepo = FakeSongRequestRepository()

    private fun TestScope.createViewModel(): ModeratorLiveViewModel {
        val viewModel = ModeratorLiveViewModel(radioRepo, ratingRepo, songRequestRepo)
        runCurrent()
        return viewModel
    }

    @Test
    fun `lädt aktuelle Sendung und Top 3 Songwünsche`() =
        runTest {
            val show =
                Show(
                    id = "show-1",
                    title = "Vormittag mit Elise",
                    host = Host("elise", "Elise Müller", "Beschreibung", null, "elise@funk.de"),
                    startsAt = Instant.parse("2026-11-21T06:00:00Z"),
                    endsAt = Instant.parse("2026-11-21T12:00:00Z"),
                )
            radioRepo.show.value = show

            val tracks = (1..5).map { i -> requestedTrack("t$i", count = 10 - i) }
            songRequestRepo.requested.value = tracks

            val viewModel = createViewModel()

            assertThat(viewModel.uiState.value.show).isEqualTo(show)
            assertThat(viewModel.uiState.value.topRequests.map { it.track.id }).containsExactly("t1", "t2", "t3")
        }

    @Test
    fun `lädt Ratingsummary für Sendung und Moderation`() =
        runTest {
            val show =
                Show(
                    id = "show-1",
                    title = "Vormittag mit Elise",
                    host = Host("elise", "Elise Müller", "Beschreibung", null, "elise@funk.de"),
                    startsAt = Instant.parse("2026-11-21T06:00:00Z"),
                    endsAt = Instant.parse("2026-11-21T12:00:00Z"),
                )
            radioRepo.show.value = show

            ratingRepo.rate(RatingTarget.Show("show-1"), 4)
            ratingRepo.rate(RatingTarget.Moderation("elise"), 5)

            val viewModel = createViewModel()

            assertThat(viewModel.uiState.value.showRatingSummary).isEqualTo(RatingSummary(mapOf(4 to 1)))
            assertThat(viewModel.uiState.value.hostRatingSummary).isEqualTo(RatingSummary(mapOf(5 to 1)))
        }

    private fun requestedTrack(
        id: String,
        count: Int,
    ) = RequestedTrack(Track(id, "Titel $id", "Interpret", null, null, null), count, Clock.System.now())

    private class FakeRadioRepository : com.iu.radio_app.data.radio.RadioRepository {
        val show = MutableStateFlow<Show?>(null)

        override val currentShow: Flow<Show?> = show
        override val nowPlaying: Flow<PlayedTrack?> = emptyFlow()
        override val upNext: Flow<PlayedTrack?> = emptyFlow()
        override val catalog: List<Track> = emptyList()
        override val hosts: List<Host> = emptyList()

        override suspend fun search(query: String): Result<List<Track>> = error("nicht gebraucht")

        override fun playlist(showId: String): Flow<List<PlayedTrack>> = emptyFlow()

        override fun showsOf(hostId: String): Flow<List<Show>> = emptyFlow()
    }

    private class FakeSongRequestRepository : com.iu.radio_app.data.songrequest.SongRequestRepository {
        val requested = MutableStateFlow<List<RequestedTrack>>(emptyList())

        override val requestedTracks: Flow<List<RequestedTrack>> = requested
        override val allSuggestions: Flow<List<com.iu.radio_app.model.SongSuggestion>> = emptyFlow()
        override val openRequests: Flow<List<SongRequest>> = emptyFlow()

        override suspend fun request(trackId: String): Result<SongRequest> = error("nicht gebraucht")

        override suspend fun suggest(artistAndTitle: String): Result<Unit> = error("nicht gebraucht")

        override suspend fun markPlayed(requestId: String) = error("nicht gebraucht")
    }
}
