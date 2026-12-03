package com.iu.radio_app.data.summary

import com.iu.radio_app.model.Rating
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** Ohne Netzwerk und ohne KI für die Betriebsart Stubs (ADR 003): fester Satz nach kurzer Wartezeit. */
class StubSummaryGenerator
    @Inject
    constructor() : SummaryGenerator {
        override suspend fun summarize(comments: List<Rating>): Result<String> {
            delay(1.seconds)
            return Result.success(SENTENCE)
        }

        private companion object {
            const val SENTENCE =
                "Die Hörer:innen mögen deine Geschichten, wünschen sich aber ein ruhigeres Tempo und weniger Gerede zwischen den Songs."
        }
    }
