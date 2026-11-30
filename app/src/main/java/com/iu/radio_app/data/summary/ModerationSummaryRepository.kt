package com.iu.radio_app.data.summary

import com.iu.radio_app.model.ModerationSummary
import com.iu.radio_app.model.Rating
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

interface ModerationSummaryRepository {
    /** Letzte Zusammenfassung für [hostId], `null` solange es keine gibt. Liegt nur im Speicher, nach App-Neustart weg. */
    fun summary(hostId: String): Flow<ModerationSummary?>

    /** Erstellt eine neue Zusammenfassung aus [comments] und ersetzt die vorige. */
    suspend fun summarize(
        hostId: String,
        comments: List<Rating>,
    ): Result<ModerationSummary>
}

/** Merkt sich Zusammenfassungen für die Laufzeit der App, erzeugt werden sie vom [SummaryGenerator]. */
@Singleton
class InMemoryModerationSummaryRepository
    @Inject
    constructor(
        private val generator: SummaryGenerator,
    ) : ModerationSummaryRepository {
        private val summaries = MutableStateFlow<Map<String, ModerationSummary>>(emptyMap())

        override fun summary(hostId: String): Flow<ModerationSummary?> = summaries.map { it[hostId] }

        override suspend fun summarize(
            hostId: String,
            comments: List<Rating>,
        ): Result<ModerationSummary> {
            val newest = comments.maxOfOrNull { it.createdAt } ?: return Result.failure(IllegalArgumentException("No comments"))
            return generator
                .summarize(comments)
                .map { ModerationSummary(it, newest) }
                .onSuccess { summary -> summaries.update { it + (hostId to summary) } }
        }
    }
