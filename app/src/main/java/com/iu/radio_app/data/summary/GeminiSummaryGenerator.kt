package com.iu.radio_app.data.summary

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.iu.radio_app.model.Rating
import javax.inject.Inject

/**
 * Zusammenfassung über Firebase AI Logic mit der Gemini Developer API, kostenloser Tarif ohne Abrechnung.
 * App Check ist für AI Logic erzwungen: Debug-Builds brauchen ein eingetragenes Debug-Token (AppCheckSetup).
 */
class GeminiSummaryGenerator
    @Inject
    constructor() : SummaryGenerator {
        private val model by lazy { Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(MODEL) }

        override suspend fun summarize(comments: List<Rating>): Result<String> =
            runCatching {
                val text = model.generateContent(SummaryPrompt.build(comments)).text?.trim()
                check(!text.isNullOrEmpty()) { "Leere Antwort der KI" }
                text
            }.onSuccess { Log.i(TAG, "Zusammenfassung aus ${comments.size} Kommentaren erstellt") }
                .onFailure { Log.w(TAG, "Zusammenfassung fehlgeschlagen", it) }

        private companion object {
            // Laut Firebase ohne Abrechnung nutzbar und für günstige, einfache Aufgaben gedacht.
            // Verfügbare Modelle: firebase.google.com/docs/ai-logic/models
            const val MODEL = "gemini-3.5-flash-lite"

            // Höchstens 23 Zeichen, sonst kürzt Android den Tag unter API 26
            const val TAG = "GeminiSummary"
        }
    }
