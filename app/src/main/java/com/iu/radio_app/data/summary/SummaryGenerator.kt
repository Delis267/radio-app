package com.iu.radio_app.data.summary

import com.iu.radio_app.model.Rating

/** Fasst Kommentare zu einer Moderation in einem Satz zusammen. Mit Stub oder Gemini über Firebase AI Logic (ADR 003). */
interface SummaryGenerator {
    suspend fun summarize(comments: List<Rating>): Result<String>
}
