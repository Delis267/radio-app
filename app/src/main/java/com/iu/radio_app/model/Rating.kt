package com.iu.radio_app.model

import kotlin.time.Instant

/** Was bewertet wird. */
sealed interface RatingTarget {
    data class Song(
        val trackId: String,
    ) : RatingTarget

    data class Show(
        val showId: String,
    ) : RatingTarget

    data class Moderation(
        val hostId: String,
    ) : RatingTarget
}

data class Rating(
    val target: RatingTarget,
    /** E-Mail der bewertenden Person, angezeigt als ihr Name. `null` bei Bewertungen, die vor diesem Feld gespeichert wurden. */
    val email: String?,
    val stars: Int,
    val comment: String?,
    val createdAt: Instant,
)

data class RatingSummary(
    /** Anzahl Bewertungen je Sternzahl (1 bis 5). */
    val countByStars: Map<Int, Int>,
) {
    val count: Int get() = countByStars.values.sum()

    /** `null`, solange es keine Bewertung gibt. */
    val average: Double?
        get() = if (count == 0) null else countByStars.entries.sumOf { (stars, n) -> stars * n }.toDouble() / count

    /** Beide Zusammenfassungen zusammen, z. B. alle Sendungen einer Moderation. */
    operator fun plus(other: RatingSummary): RatingSummary =
        RatingSummary((countByStars.keys + other.countByStars.keys).associateWith { (countByStars[it] ?: 0) + (other.countByStars[it] ?: 0) })

    companion object {
        val EMPTY = RatingSummary(emptyMap())

        /** Zählt [ratings] je Sternzahl. */
        fun of(ratings: List<Rating>) = RatingSummary(ratings.groupingBy { it.stars }.eachCount())
    }
}
