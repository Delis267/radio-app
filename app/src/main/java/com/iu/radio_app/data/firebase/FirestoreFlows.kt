package com.iu.radio_app.data.firebase

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlin.time.Instant

/**
 * Liefert bei einem Lesefehler [fallback] statt abzustürzen und loggt den Fehler unter [tag].
 * Danach endet der Flow. Deshalb gehört er an die einzelne Firestore-Abfrage innerhalb von `flatMapLatest`,
 * nicht ans Ende der Kette: Dann läuft die äußere Anmeldung weiter und eine erneute Anmeldung fragt wieder ab.
 */
internal fun <T> Flow<T>.orOnError(
    tag: String,
    what: String,
    fallback: T,
): Flow<T> =
    catch {
        Log.w(tag, "$what nicht lesbar, zeige Ersatzwert", it)
        emit(fallback)
    }

/**
 * Zeitstempel aus [field] als [Instant], `null` wenn er fehlt.
 * Eigene, noch nicht bestätigte Schreibvorgänge haben noch keinen Zeitstempel des Servers: dann den geschätzten.
 */
internal fun DocumentSnapshot.instantOf(field: String): Instant? =
    getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?.let { Instant.fromEpochSeconds(it.seconds, it.nanoseconds) }
