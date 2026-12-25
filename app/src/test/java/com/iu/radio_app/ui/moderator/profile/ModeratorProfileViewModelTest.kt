package com.iu.radio_app.ui.moderator.profile

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.data.auth.FakeAuthRepository
import com.iu.radio_app.data.rating.FakeRatingRepository
import com.iu.radio_app.data.summary.InMemoryModerationSummaryRepository
import com.iu.radio_app.data.summary.SummaryGenerator
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class ModeratorProfileViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository(hostId = HOST_ID)
    private val ratings = FakeRatingRepository()
    private val generator = FakeSummaryGenerator()

    private suspend fun signedInViewModel(): ModeratorProfileViewModel {
        auth.signIn("test@radio.app", "passwort")
        return ModeratorProfileViewModel(auth, ratings, InMemoryModerationSummaryRepository(generator))
    }

    @Test
    fun `zeigt Bewertungen und Kommentare der eigenen Moderation`() =
        runTest {
            ratings.others.value = listOf(OLD, NEW) + WITHOUT_COMMENT + Rating(RatingTarget.Moderation("andere"), null, 1, "Andere Moderation", NEWEST.createdAt)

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

            ratings.others.value = listOf(NEW)

            assertThat(viewModel.uiState.value.hasRatings).isTrue()
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(NEW)
        }

    @Test
    fun `Kriterium und Richtung lassen sich unabhaengig umschalten`() =
        runTest {
            // Gleich viele Sterne wie NEW, aber älter als OLD
            val bestOld = NEW.copy(createdAt = Instant.parse("2026-10-28T09:00:00Z"))
            ratings.others.value = listOf(OLD, bestOld, NEW)
            val viewModel = signedInViewModel()
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(NEW, OLD, bestOld)

            viewModel.onToggleSort()
            assertThat(viewModel.uiState.value.sort).isEqualTo(CommentSort.RATING)
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(NEW, bestOld, OLD)

            viewModel.onToggleDirection()
            assertThat(viewModel.uiState.value.sort).isEqualTo(CommentSort.RATING)
            // Schlechteste zuerst, bei gleicher Sternzahl weiter die neueren
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(OLD, NEW, bestOld)

            viewModel.onToggleSort()
            assertThat(viewModel.uiState.value.sort).isEqualTo(CommentSort.DATE)
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(bestOld, OLD, NEW)

            viewModel.onToggleDirection()
            assertThat(viewModel.uiState.value.sortedComments).containsExactly(NEW, OLD, bestOld)
        }

    @Test
    fun `nach dem Abmelden ist nichts mehr zu sehen`() =
        runTest {
            ratings.others.value = listOf(NEW)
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

    @Test
    fun `KI-Karte erscheint erst ab drei Kommentaren`() =
        runTest {
            ratings.others.value = listOf(OLD, NEW)
            val viewModel = signedInViewModel()
            assertThat(viewModel.uiState.value.showSummaryCard).isFalse()
            assertThat(viewModel.uiState.value.canSummarize).isFalse()

            ratings.others.value = listOf(OLDEST, OLD, NEW)

            assertThat(viewModel.uiState.value.showSummaryCard).isTrue()
            assertThat(viewModel.uiState.value.canSummarize).isTrue()
        }

    @Test
    fun `Oeffnen fasst automatisch zusammen, erneut nur bei neuen Kommentaren`() =
        runTest {
            ratings.others.value = listOf(OLDEST, OLD, NEW)
            val viewModel = signedInViewModel()

            viewModel.onOpened()
            assertThat(viewModel.uiState.value.aiSummary?.text).isEqualTo(FakeSummaryGenerator.SENTENCE)

            viewModel.onOpened()
            assertThat(generator.calls).isEqualTo(1)

            // Neuer Kommentar bei offenem Tab: noch keine Anfrage, erst beim nächsten Öffnen
            ratings.others.value = listOf(OLDEST, OLD, NEW, NEWEST)
            assertThat(generator.calls).isEqualTo(1)
            viewModel.onOpened()
            assertThat(generator.calls).isEqualTo(2)
        }

    @Test
    fun `Oeffnen mit weniger als drei Kommentaren fragt die KI nicht`() =
        runTest {
            ratings.others.value = listOf(OLD, NEW)

            signedInViewModel().onOpened()

            assertThat(generator.calls).isEqualTo(0)
        }

    @Test
    fun `Zusammenfassen zeigt den Satz und sperrt bis zum naechsten neuen Kommentar`() =
        runTest {
            ratings.others.value = listOf(OLDEST, OLD, NEW)
            val viewModel = signedInViewModel()

            viewModel.onSummarize()

            assertThat(viewModel.uiState.value.aiSummary?.text).isEqualTo(FakeSummaryGenerator.SENTENCE)
            assertThat(viewModel.uiState.value.canSummarize).isFalse()
            viewModel.onSummarize()
            assertThat(generator.calls).isEqualTo(1)

            ratings.others.value = listOf(OLDEST, OLD, NEW, NEWEST)
            assertThat(viewModel.uiState.value.canSummarize).isTrue()
        }

    @Test
    fun `Fehler zeigt Hinweis und laesst neuen Versuch zu`() =
        runTest {
            generator.fail = true
            ratings.others.value = listOf(OLDEST, OLD, NEW)
            val viewModel = signedInViewModel()

            viewModel.onSummarize()

            assertThat(viewModel.uiState.value.summaryFailed).isTrue()
            assertThat(viewModel.uiState.value.summarizing).isFalse()
            assertThat(viewModel.uiState.value.aiSummary).isNull()
            assertThat(viewModel.uiState.value.canSummarize).isTrue()

            generator.fail = false
            viewModel.onSummarize()
            assertThat(viewModel.uiState.value.summaryFailed).isFalse()
        }

    @Test
    fun `Zusammenfassung bleibt fuer ein neues ViewModel erhalten`() =
        runTest {
            ratings.others.value = listOf(OLDEST, OLD, NEW)
            val repository = InMemoryModerationSummaryRepository(generator)
            auth.signIn("test@radio.app", "passwort")
            ModeratorProfileViewModel(auth, ratings, repository).onSummarize()

            val reopened = ModeratorProfileViewModel(auth, ratings, repository)

            assertThat(reopened.uiState.value.aiSummary?.text).isEqualTo(FakeSummaryGenerator.SENTENCE)
            assertThat(reopened.uiState.value.canSummarize).isFalse()
        }

    private class FakeSummaryGenerator : SummaryGenerator {
        var fail = false
        var calls = 0

        override suspend fun summarize(comments: List<Rating>): Result<String> {
            calls++
            return if (fail) Result.failure(IllegalStateException("offline")) else Result.success(SENTENCE)
        }

        companion object {
            const val SENTENCE = "Etwas langsamer sprechen."
        }
    }

    private companion object {
        const val HOST_ID = "elise"
        val SUMMARY = RatingSummary(mapOf(5 to 3, 3 to 1))
        val OLD = Rating(RatingTarget.Moderation(HOST_ID), "Nutzer 2", 3, "Etwas zu schnell", Instant.parse("2026-10-29T10:08:00Z"))
        val NEW = Rating(RatingTarget.Moderation(HOST_ID), "Nutzer 1", 5, "Super", Instant.parse("2026-10-30T10:24:00Z"))
        val OLDEST = Rating(RatingTarget.Moderation(HOST_ID), "Nutzer 3", 4, "Gute Musik", Instant.parse("2026-10-28T10:24:00Z"))
        val NEWEST = Rating(RatingTarget.Moderation(HOST_ID), "Nutzer 4", 2, "Zu viel Gerede", Instant.parse("2026-10-31T09:00:00Z"))

        /** Zwei Bewertungen ohne Kommentar, mit [OLD] und [NEW] ergibt das [SUMMARY]. */
        val WITHOUT_COMMENT =
            (5..6).map { Rating(RatingTarget.Moderation(HOST_ID), "Nutzer $it", 5, null, Instant.parse("2026-10-27T10:00:00Z")) }
    }
}
