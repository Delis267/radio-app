package com.iu.radio_app.data.auth

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.model.User
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Anmeldung mit E-Mail und Passwort über Firebase Auth (ADR 003). Konten werden nur in der Firebase Console angelegt.
 * Firebase merkt sich die Anmeldung auf dem Gerät, nach einem Neustart ist die Person weiter angemeldet.
 */
@Singleton
class FirebaseAuthRepository
    @Inject
    constructor(
        private val auth: FirebaseAuth,
        private val radio: RadioRepository,
    ) : AuthRepository {
        override val currentUser: Flow<User?> =
            callbackFlow {
                val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toUser()) }
                auth.addAuthStateListener(listener)
                awaitClose { auth.removeAuthStateListener(listener) }
            }.distinctUntilChanged()

        override suspend fun signIn(
            email: String,
            password: String,
        ): Result<User> =
            runCatching {
                val firebaseUser = auth.signInWithEmailAndPassword(email, password).await().user
                checkNotNull(firebaseUser?.toUser()) { "Firebase lieferte nach der Anmeldung keine Person" }
            }.recoverCatching { error ->
                throw when (error) {
                    is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> InvalidCredentialsException()
                    else -> error
                }
            }.onSuccess { Log.i(TAG, "Angemeldet, Moderation: ${it.hostId ?: "nein"}") }
                .onFailure { Log.w(TAG, "Anmeldung fehlgeschlagen", it) }

        override suspend fun signOut() {
            auth.signOut()
            Log.i(TAG, "Abgemeldet")
        }

        private fun FirebaseUser.toUser(): User? = email?.let { User.of(uid, it, radio.hosts) }

        private companion object {
            // Höchstens 23 Zeichen, sonst kürzt Android den Tag unter API 26
            const val TAG = "FirebaseAuth"
        }
    }
