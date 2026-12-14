package com.iu.radio_app.ui.components

import com.iu.radio_app.model.RatingSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

// Gemeinsame Formate für Datum, Uhrzeit und Bewertungen, damit alle Screens gleich formatieren.
// SimpleDateFormat statt java.time, das gibt es erst ab API 26 (minSdk ist 25). Zeitzone ist die des Geräts.

/** z. B. „30.10.2026“ */
fun formatDate(instant: Instant): String = format("dd.MM.yyyy", instant)

/** z. B. „09:05“, „Uhr“ ergänzt der Screen über eine String-Ressource. */
fun formatTime(instant: Instant): String = format("HH:mm", instant)

/** Nur die Stunde ohne führende Null, z. B. „6“ für eine Sendung von 6 bis 12 Uhr. */
fun formatHour(instant: Instant): String = format("H", instant)

/** Durchschnitt mit einer Nachkommastelle, z. B. „4,2“. Ohne Bewertung ein Gedankenstrich. */
fun formatAverage(summary: RatingSummary): String = summary.average?.let { String.format(Locale.GERMANY, "%.1f", it) } ?: NO_AVERAGE

private const val NO_AVERAGE = "–"

private fun format(
    pattern: String,
    instant: Instant,
) = SimpleDateFormat(pattern, Locale.GERMANY).format(Date(instant.toEpochMilliseconds()))
