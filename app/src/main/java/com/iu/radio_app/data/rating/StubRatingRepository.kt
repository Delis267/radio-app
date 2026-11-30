package com.iu.radio_app.data.rating

import com.iu.radio_app.data.auth.StubAuthRepository
import com.iu.radio_app.data.radio.SimulatedStation
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Datenquelle ohne Netzwerk für lokale Entwicklung (ADR 003). Später ersetzt durch Firestore.
 * Neben den eigenen Bewertungen kennt sie [samples] anderer Hörer:innen, damit Zusammenfassungen
 * und Kommentare nicht leer sind. Die App startet mit [sampleRatings], Tests ohne Beispiele.
 */
@Singleton
class StubRatingRepository(
    private val samples: List<Rating>,
) : RatingRepository {
    @Inject
    constructor() : this(sampleRatings(Clock.System.now()))

    // Eigene Bewertungen, je Ziel höchstens eine
    private val mine = MutableStateFlow<Map<RatingTarget, Rating>>(emptyMap())

    private val all: Flow<List<Rating>> = mine.map { samples + it.values }

    override fun myRating(target: RatingTarget): Flow<Rating?> = mine.map { it[target] }

    override suspend fun rate(
        target: RatingTarget,
        stars: Int,
        comment: String?,
    ): Result<Unit> {
        mine.update { it + (target to Rating(target, StubAuthRepository.DEMO_EMAIL, stars, comment, Clock.System.now())) }
        return Result.success(Unit)
    }

    override fun summary(target: RatingTarget): Flow<RatingSummary> = all.map { ratings -> summaryOf(ratings.filter { it.target == target }) }

    override fun summaries(targets: Set<RatingTarget>): Flow<Map<RatingTarget, RatingSummary>> =
        all.map { ratings -> targets.associateWith { target -> summaryOf(ratings.filter { it.target == target }) } }

    override fun comments(hostId: String): Flow<List<Rating>> =
        all.map { ratings ->
            ratings
                .filter { it.target == RatingTarget.Moderation(hostId) && it.comment != null }
                .sortedByDescending { it.createdAt }
        }

    private fun summaryOf(ratings: List<Rating>) = RatingSummary(ratings.groupingBy { it.stars }.eachCount())

    companion object {
        /** Beispielbewertungen für Moderationen und Sendungen des simulierten Senders, zeitlich vor [now]. */
        fun sampleRatings(now: Instant): List<Rating> {
            val elise = RatingTarget.Moderation(SimulatedStation.ELISE.id)
            val tom = RatingTarget.Moderation(SimulatedStation.TOM.id)
            val showElise = RatingTarget.Show("sendung-elise")
            val showTom = RatingTarget.Show("sendung-tom")

            fun rating(
                target: RatingTarget,
                email: String,
                stars: Int,
                ago: Duration,
                comment: String? = null,
            ) = Rating(target, email, stars, comment, now - ago)

            /** [stars] je Bewertung, ohne Kommentar, im Abstand von [step] nach [start] zurück. */
            fun silent(
                target: RatingTarget,
                start: Duration,
                step: Duration,
                vararg stars: Int,
            ) = stars.mapIndexed { i, s -> rating(target, "hoerer${i + 1}@radio-app.test", s, start + step * i) }

            return listOf(
                rating(elise, "lena@radio-app.test", 5, 3.hours, "Deine Geschichten machen den Vormittag besser!"),
                rating(elise, "jonas@radio-app.test", 3, 27.hours, "Spannende Themen! Mir war die Moderation heute etwas zu schnell."),
                rating(elise, "mia@radio-app.test", 5, 51.hours, "Super Moderation"),
                rating(elise, "paul@radio-app.test", 4, 75.hours, "Der Verkehrsbericht kam genau rechtzeitig, danke!"),
                rating(elise, "sophie@radio-app.test", 5, 120.hours, "Ohne dich komme ich morgens nicht aus dem Bett."),
                rating(elise, "ben@radio-app.test", 2, 170.hours, "Zu viel Gerede zwischen den Songs."),
                rating(tom, "emma@radio-app.test", 4, 5.hours, "Die Fakten über Oktopusse waren großartig."),
                rating(tom, "luca@radio-app.test", 5, 30.hours, "Bester Humor im ganzen Programm."),
                rating(tom, "hannah@radio-app.test", 3, 80.hours, "Gute Gäste, aber die Musik passte nicht immer."),
                rating(tom, "noah@radio-app.test", 1, 140.hours, "Leider gar nicht mein Fall."),
            ) +
                silent(elise, 4.hours, 9.hours, 5, 5, 5, 5, 5, 5, 4, 4, 5, 5, 3, 5, 5, 1) +
                silent(tom, 6.hours, 11.hours, 4, 4, 5, 3, 4, 2, 5, 4) +
                silent(showElise, 2.hours, 7.hours, 5, 4, 5, 5, 3, 4, 5, 4, 5) +
                silent(showTom, 8.hours, 13.hours, 4, 3, 5, 2, 4, 4)
        }
    }
}
