package com.iu.radio_app.data.rating

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.iu.radio_app.data.auth.AuthRepository
import com.iu.radio_app.data.firebase.instantOf
import com.iu.radio_app.data.firebase.orOnError
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [RatingRepository] auf Firestore mit Live-Updates (ADR 003, ADR 011). Aufbau der Dokumente in [RatingDocument].
 *
 * Lesen und Schreiben nur mit Anmeldung, die `userId` ist die ID der angemeldeten Person ([AuthRepository]).
 * Lesefehler (z. B. Regel verweigert) werden geloggt und als „keine Bewertung“
 * geliefert, damit die App nicht abstürzt. Schreibfehler kommen als [Result.failure] zurück.
 */
@Singleton
class FirestoreRatingRepository
    @Inject
    constructor(
        private val db: FirebaseFirestore,
        private val auth: AuthRepository,
    ) : RatingRepository {
        private val ratings get() = db.collection(RatingDocument.COLLECTION)

        /** ID der angemeldeten Person, `null` ohne Anmeldung. Wechselt die Person, laufen alle Abfragen neu. */
        private val userId: Flow<String?> = auth.currentUser.map { it?.id }.distinctUntilChanged()

        @OptIn(ExperimentalCoroutinesApi::class)
        override fun myRating(target: RatingTarget): Flow<Rating?> =
            userId
                .flatMapLatest { id ->
                    if (id == null) {
                        flowOf(null)
                    } else {
                        ratings
                            .document(RatingDocument.id(id, target))
                            .snapshots()
                            .map { it.toRating() }
                            .orOnError(TAG, "Eigene Bewertung $target", null)
                    }
                }

        override suspend fun rate(
            target: RatingTarget,
            stars: Int,
            comment: String?,
        ): Result<Unit> =
            runCatching {
                val user = checkNotNull(auth.currentUser.first()) { "Bewerten nur mit Anmeldung" }
                val userId = user.id
                val fields = RatingDocument.fields(userId, user.email, target, stars, comment) +
                    (RatingDocument.CREATED_AT to FieldValue.serverTimestamp())
                ratings.document(RatingDocument.id(userId, target)).set(fields).await()
                Log.i(TAG, "Bewertung gespeichert: $target, $stars Sterne")
            }.onFailure { Log.w(TAG, "Bewertung $target nicht gespeichert", it) }
                .map { }

        override fun summary(target: RatingTarget): Flow<RatingSummary> =
            ratingsOf(target).map(RatingSummary::of)

        override fun summaries(targets: Set<RatingTarget>): Flow<Map<RatingTarget, RatingSummary>> =
            if (targets.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(targets.map { target -> summary(target).map { target to it } }) { it.toMap() }
            }

        // Sortiert auf dem Gerät statt mit orderBy, das bräuchte einen zusammengesetzten Index im Projekt
        override fun comments(hostId: String): Flow<List<Rating>> =
            ratingsOf(RatingTarget.Moderation(hostId))
                .map { all -> all.filter { it.comment != null }.sortedByDescending { it.createdAt } }

        /** Alle Bewertungen für [target]. Ohne Anmeldung oder bei einem Lesefehler keine, die Regeln lassen nur Angemeldete lesen. */
        @OptIn(ExperimentalCoroutinesApi::class)
        private fun ratingsOf(target: RatingTarget): Flow<List<Rating>> =
            userId.flatMapLatest { id ->
                if (id == null) {
                    flowOf(emptyList())
                } else {
                    ratings
                        .whereEqualTo(RatingDocument.TARGET_TYPE, RatingDocument.typeOf(target))
                        .whereEqualTo(RatingDocument.TARGET_ID, RatingDocument.idOf(target))
                        .snapshots()
                        .map { snapshot -> snapshot.documents.mapNotNull { it.toRating() } }
                        .orOnError(TAG, "Bewertungen $target", emptyList())
                }
            }

        private fun DocumentSnapshot.toRating(): Rating? {
            val fields = data ?: return null
            return RatingDocument.toRating(fields, instantOf(RatingDocument.CREATED_AT)).also {
                if (it == null) Log.w(TAG, "Bewertung ${reference.path} unvollständig oder unbekannt, übersprungen")
            }
        }

        private companion object {
            // Höchstens 23 Zeichen, sonst kürzt Android den Tag unter API 26
            const val TAG = "FirestoreRatings"
        }
    }
