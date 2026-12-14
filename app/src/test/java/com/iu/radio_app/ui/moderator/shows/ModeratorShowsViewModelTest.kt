package com.iu.radio_app.ui.moderator.shows

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.data.auth.FakeAuthRepository
import com.iu.radio_app.data.radio.FakeRadioRepository
import com.iu.radio_app.data.rating.FakeRatingRepository
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import com.iu.radio_app.model.Show
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class ModeratorShowsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val ratings = FakeRatingRepository()

    private suspend fun viewModel(hostId: String? = HOST.id): ModeratorShowsViewModel {
        val auth = FakeAuthRepository(hostId = hostId)
        auth.signIn("test@radio.app", "passwort")
        return ModeratorShowsViewModel(auth, FakeRadioRepository(program = listOf(MORNING, OLDIES, SUNDAY)), ratings)
    }

    @Test
    fun `ohne Moderation keine Sendungen`() =
        runTest {
            val state = viewModel(hostId = null).uiState.value

            assertThat(state.shows).isEmpty()
            assertThat(state.topRated).isNull()
        }

    @Test
    fun `sortiert nach Durchschnitt, Umschalten nach Stimmen, unbewertete stehen hinten`() =
        runTest {
            rate(MORNING, 5)
            repeat(3) { rate(OLDIES, 4) }
            val viewModel = viewModel()

            assertThat(viewModel.uiState.value.sortedShows.map { it.show.id }).containsExactly(MORNING.id, OLDIES.id, SUNDAY.id)

            viewModel.onToggleSort()

            assertThat(viewModel.uiState.value.sort).isEqualTo(ShowSort.VOTES)
            assertThat(viewModel.uiState.value.sortedShows.map { it.show.id }).containsExactly(OLDIES.id, MORNING.id, SUNDAY.id)
        }

    @Test
    fun `beliebteste Sendung hat den besten Durchschnitt, bei Gleichstand mehr Stimmen`() =
        runTest {
            rate(MORNING, 4)
            repeat(2) { rate(OLDIES, 4) }

            val state = viewModel().uiState.value

            assertThat(state.topRated?.show).isEqualTo(OLDIES)
            assertThat(state.topRated?.summary).isEqualTo(RatingSummary(mapOf(4 to 2)))
        }

    @Test
    fun `gleich bewertete Sendungen stehen alphabetisch`() =
        runTest {
            val state = viewModel().uiState.value

            assertThat(state.sortedShows.map { it.show.title }).containsExactly("Oldies", "Sunday Blues", "Vormittag")
        }

    private fun rate(
        show: Show,
        stars: Int,
    ) {
        ratings.others.value += Rating(RatingTarget.Show(show.id), null, stars, null, START)
    }

    private companion object {
        val START: Instant = Instant.parse("2026-12-10T08:00:00Z")
        val HOST = Host("elise", "Elise Müller", "", null, "elise@radio-app.test")
        val MORNING = Show("morning", "Vormittag", HOST, START, START)
        val OLDIES = Show("oldies", "Oldies", HOST, START, START)
        val SUNDAY = Show("sunday", "Sunday Blues", HOST, START, START)
    }
}
