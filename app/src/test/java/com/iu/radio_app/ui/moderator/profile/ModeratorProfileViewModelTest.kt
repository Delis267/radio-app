package com.iu.radio_app.ui.moderator.profile

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.data.auth.FakeAuthRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.data.rating.StubRatingRepository
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class ModeratorProfileViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository(hostId = HOST_ID)
    private val ratings = FakeRatingRepository()

    private suspend fun signedInViewModel(): ModeratorProfileViewModel {
        auth.signIn("test@radio.app", "passwort")
        return ModeratorProfileViewModel(auth, ratings)
    }

    @Test
    fun `zeigt Bewertungen und Kommentare der eigenen Moderation`() =
        runTest {
            ratings.summaries.value = mapOf(HOST_ID to SUMMARY, "andere" to RatingSummary(mapOf(1 to 9)))
            ratings.comments.value = listOf(OLD, NEW)

            val state = signedInViewModel().uiState.value

            assertThat(state.loaded).isTrue()
            assertThat(state.summary).isEqualTo(SUMMARY)
            assertThat(state.sortedComments).containsExactly(NEW, OLD)
        }

    @Test
    fun `neue Bewertungen erscheinen ohne Neuladen`() =
        runTest {
            val viewModel = signedInViewModel()
            assertThat(viewModel.uiState.value.hasRatings).isFalse()

            ratings.summaries.value = mapOf(HOST_ID to SUMMARY)
            ratings.comments.value = listOf(NEW)

            assertThat(viewModel.uiState.value.hasRatings).isTrue()
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(NEW)
        }

    @Test
    fun `Datum-Button schaltet zwischen neueste und aelteste zuerst um`() =
        runTest {
            ratings.comments.value = listOf(NEW, OLD)
            val viewModel = signedInViewModel()

            viewModel.onToggleOrder()
            assertThat(viewModel.uiState.value.order).isEqualTo(CommentOrder.OLDEST_FIRST)
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(OLD, NEW)

            viewModel.onToggleOrder()
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(NEW, OLD)
        }

    @Test
    fun `nach dem Abmelden ist nichts mehr zu sehen`() =
        runTest {
            ratings.summaries.value = mapOf(HOST_ID to SUMMARY)
            ratings.comments.value = listOf(NEW)
            val viewModel = signedInViewModel()

            auth.signOut()

            assertThat(viewModel.uiState.value.hasRatings).isFalse()
            assertThat(viewModel.uiState.value.comments).isEmpty()
        }

    @Test
    fun `Anteile je Sternzahl in ganzen Prozent`() {
        val state = ModeratorProfileUiState(summary = RatingSummary(mapOf(5 to 175, 4 to 7, 3 to 3, 2 to 2, 1 to 1)))

        assertThat((5 downTo 1).map(state::percentOf)).containsExactly(93, 4, 2, 1, 1)
    }

    @Test
    fun `ohne Bewertungen sind alle Anteile null`() {
        assertThat(ModeratorProfileUiState().percentOf(5)).isEqualTo(0)
    }

    /** Liefert vorgegebene Zusammenfassungen je Moderation und Kommentare der eigenen Moderation. */
    private class FakeRatingRepository : RatingRepository by StubRatingRepository(samples = emptyList()) {
        val summaries = MutableStateFlow<Map<String, RatingSummary>>(emptyMap())
        val comments = MutableStateFlow<List<Rating>>(emptyList())

        override fun summary(target: RatingTarget): Flow<RatingSummary> =
            summaries.map { all -> (target as? RatingTarget.Moderation)?.let { all[it.hostId] } ?: RatingSummary(emptyMap()) }

        override fun comments(hostId: String): Flow<List<Rating>> = comments.map { all -> all.filter { it.target == RatingTarget.Moderation(hostId) } }
    }

    private companion object {
        const val HOST_ID = "elise"
        val SUMMARY = RatingSummary(mapOf(5 to 3, 3 to 1))
        val OLD = Rating(RatingTarget.Moderation(HOST_ID), "Nutzer 2", 3, "Etwas zu schnell", Instant.parse("2026-10-29T10:08:00Z"))
        val NEW = Rating(RatingTarget.Moderation(HOST_ID), "Nutzer 1", 5, "Super", Instant.parse("2026-10-30T10:24:00Z"))
    }
}
