package com.iu.radio_app.data.rating

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isNotEmpty
import assertk.assertions.isNull
import com.iu.radio_app.data.radio.SimulatedStation
import com.iu.radio_app.model.RatingTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Clock

class StubRatingRepositoryTest {
    // Echte Uhr, weil auch eigene Bewertungen sie nutzen und neuer als die Beispiele sein sollen
    private val now = Clock.System.now()
    private val stub = StubRatingRepository(StubRatingRepository.sampleRatings(now))
    private val elise = SimulatedStation.ELISE.id

    @Test
    fun `Beispiele liefern Bewertungen fuer jede Moderation und Sendung`() =
        runTest {
            val targets =
                setOf(
                    RatingTarget.Moderation(elise),
                    RatingTarget.Moderation(SimulatedStation.TOM.id),
                    RatingTarget.Show("sendung-elise"),
                    RatingTarget.Show("sendung-tom"),
                )

            stub.summaries(targets).first().values.forEach { assertThat(it.count).isGreaterThan(0) }
        }

    @Test
    fun `Kommentare der Moderation sind neueste zuerst und liegen vor jetzt`() =
        runTest {
            val comments = stub.comments(elise).first()

            assertThat(comments).isNotEmpty()
            assertThat(comments).isEqualTo(comments.sortedByDescending { it.createdAt })
            comments.forEach { assertThat(now).isGreaterThan(it.createdAt) }
        }

    @Test
    fun `Beispiele zaehlen nicht als eigene Bewertung`() =
        runTest {
            assertThat(stub.myRating(RatingTarget.Moderation(elise)).first()).isNull()
        }

    @Test
    fun `eigene Bewertung kommt zu den Beispielen hinzu`() =
        runTest {
            val target = RatingTarget.Moderation(elise)
            val before = stub.summary(target).first().count

            stub.rate(target, 5, "Toll")
            stub.rate(target, 4, "Doch nur gut")

            assertThat(stub.summary(target).first().count).isEqualTo(before + 1)
            assertThat(stub.comments(elise).first().first().comment).isEqualTo("Doch nur gut")
        }
}
