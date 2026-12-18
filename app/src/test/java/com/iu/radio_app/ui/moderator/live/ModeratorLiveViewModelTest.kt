@file:OptIn(ExperimentalCoroutinesApi::class)

package com.iu.radio_app.ui.moderator.live

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.data.auth.FakeAuthRepository
import com.iu.radio_app.data.radio.FakeRadioRepository
import com.iu.radio_app.data.rating.FakeRatingRepository
import com.iu.radio_app.data.songrequest.FakeSongRequestRepository
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Show
import com.iu.radio_app.model.Track
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class ModeratorLiveViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository(hostId = ELISE.id)
    private val radio = FakeRadioRepository(current = null, program = listOf(ELISE_SHOW, ELISE_SUNDAY, TOM_SHOW))
    private val ratings = FakeRatingRepository()
    private val songRequests = FakeSongRequestRepository()

    private suspend fun TestScope.signedInViewModel(): ModeratorLiveViewModel {
        auth.signIn("test@radio.app", "passwort")
        val viewModel = ModeratorLiveViewModel(auth, radio, ratings, songRequests)
        runCurrent()
        return viewModel
    }

    @Test
    fun `zeigt die laufende Sendung und die drei meistgewuenschten Titel`() =
        runTest {
            radio.current.value = ELISE_SHOW
            songRequests.tracks.value = (1..5).map { requestedTrack("t$it", count = 10 - it) }

            val state = signedInViewModel().uiState.value

            assertThat(state.show).isEqualTo(ELISE_SHOW)
            assertThat(state.topRequests.map { it.track.id }).containsExactly("t1", "t2", "t3")
        }

    @Test
    fun `Sendungen zeigt den Schnitt ueber alle eigenen Sendungen, Moderation die eigene`() =
        runTest {
            ratings.rate(RatingTarget.Show(ELISE_SHOW.id), 4)
            ratings.rate(RatingTarget.Show(ELISE_SUNDAY.id), 2)
            ratings.rate(RatingTarget.Show(TOM_SHOW.id), 1)
            ratings.rate(RatingTarget.Moderation(ELISE.id), 5)
            ratings.rate(RatingTarget.Moderation(TOM.id), 1)

            val state = signedInViewModel().uiState.value

            assertThat(state.showsRatingSummary).isEqualTo(RatingSummary(mapOf(4 to 1, 2 to 1)))
            assertThat(state.hostRatingSummary).isEqualTo(RatingSummary(mapOf(5 to 1)))
        }

    @Test
    fun `moderiert gerade jemand anderes, bleiben die Bewertungen die eigenen`() =
        runTest {
            radio.current.value = TOM_SHOW
            ratings.rate(RatingTarget.Show(ELISE_SHOW.id), 4)
            ratings.rate(RatingTarget.Moderation(TOM.id), 1)

            val state = signedInViewModel().uiState.value

            assertThat(state.show).isEqualTo(TOM_SHOW)
            assertThat(state.showsRatingSummary).isEqualTo(RatingSummary(mapOf(4 to 1)))
            assertThat(state.hostRatingSummary).isEqualTo(RatingSummary.EMPTY)
        }

    @Test
    fun `endet die Sendung, verschwindet sie aus dem Kopf`() =
        runTest {
            radio.current.value = ELISE_SHOW
            val viewModel = signedInViewModel()

            radio.current.value = null
            runCurrent()

            assertThat(viewModel.uiState.value.show).isNull()
        }

    private fun requestedTrack(
        id: String,
        count: Int,
    ) = RequestedTrack(Track(id, "Titel $id", "Interpret", null, null, null), count, START)

    private companion object {
        val START: Instant = Instant.parse("2026-11-21T06:00:00Z")
        val END: Instant = Instant.parse("2026-11-21T12:00:00Z")
        val ELISE = Host("elise", "Elise Müller", "Beschreibung", null, "elise@radio-app.test")
        val TOM = Host("tom", "Tom Berger", "Beschreibung", null, "tom@radio-app.test")
        val ELISE_SHOW = Show("sendung-elise", "Vormittag mit Elise", ELISE, START, END)
        val ELISE_SUNDAY = Show("sunday-blues", "Sunday Blues", ELISE, START, END)
        val TOM_SHOW = Show("sendung-tom", "Nachmittag mit Tom", TOM, START, END)
    }
}
