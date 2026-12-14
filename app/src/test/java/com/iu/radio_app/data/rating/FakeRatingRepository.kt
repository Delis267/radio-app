package com.iu.radio_app.data.rating

import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/**
 * Fake für die UI-Seite (ADR 006). Rechnet wie [StubRatingRepository], aber Tests steuern ihn:
 * - [others] sind Bewertungen anderer Hörer:innen und lassen sich jederzeit ändern, Zusammenfassungen und Kommentare folgen live.
 * - Eigene Bewertungen speichert [rate], je Ziel höchstens eine. Mit [pending] wartet es auf den Test, mit [fail] scheitert es.
 */
class FakeRatingRepository : RatingRepository {
    val others = MutableStateFlow<List<Rating>>(emptyList())

    /** Wenn gesetzt, wartet [rate], bis der Test es freigibt. */
    var pending: CompletableDeferred<Unit>? = null

    /** Wenn `true`, scheitert [rate] und speichert nichts. */
    var fail = false

    /** Wie oft [rate] aufgerufen wurde, auch erfolglos. */
    var calls = 0

    private val mine = MutableStateFlow<Map<RatingTarget, Rating>>(emptyMap())

    private val all: Flow<List<Rating>> = combine(others, mine) { others, mine -> others + mine.values }

    override fun myRating(target: RatingTarget): Flow<Rating?> = mine.map { it[target] }

    override suspend fun rate(
        target: RatingTarget,
        stars: Int,
        comment: String?,
    ): Result<Unit> {
        calls++
        pending?.await()
        if (fail) return Result.failure(IllegalStateException("offline"))
        mine.update { it + (target to Rating(target, EMAIL, stars, comment, Clock.System.now())) }
        return Result.success(Unit)
    }

    override fun summary(target: RatingTarget): Flow<RatingSummary> = all.map { ratings -> RatingSummary.of(ratings.filter { it.target == target }) }

    override fun summaries(targets: Set<RatingTarget>): Flow<Map<RatingTarget, RatingSummary>> =
        all.map { ratings -> targets.associateWith { target -> RatingSummary.of(ratings.filter { it.target == target }) } }

    override fun comments(hostId: String): Flow<List<Rating>> =
        all.map { ratings ->
            ratings.filter { it.target == RatingTarget.Moderation(hostId) && it.comment != null }.sortedByDescending { it.createdAt }
        }

    private companion object {
        const val EMAIL = "test@radio.app"
    }
}
