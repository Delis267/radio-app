package com.iu.radio_app.data.auth

import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.radio.SimulatedStation
import com.iu.radio_app.model.User
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * Datenquelle ohne Netzwerk für die Betriebsart Stubs (ADR 003).
 * Kennt ein Konto für Hörer:innen ([DEMO_EMAIL]) und eines für die Moderation ([DEMO_HOST_EMAIL]).
 * Statt der E-Mail gehen auch die Kurznamen [LISTENER_SHORTCUT] und [HOST_SHORTCUT] mit beliebigem Passwort.
 */
@Singleton
class StubAuthRepository
    @Inject
    constructor(
        private val radio: RadioRepository,
    ) : AuthRepository {
        private val user = MutableStateFlow<User?>(null)

        override val currentUser: StateFlow<User?> = user

        override suspend fun signIn(
            email: String,
            password: String,
        ): Result<User> {
            delay(SIMULATED_LATENCY_MS.milliseconds)
            // Kurzname: Passwort egal, angemeldet wird das zugehörige Demo-Konto
            val shortcut = SHORTCUTS.entries.find { it.key.equals(email, ignoreCase = true) }?.value
            val account = shortcut ?: email.takeIf { it in DEMO_ACCOUNTS && password == DEMO_PASSWORD }
            if (account == null) {
                return Result.failure(InvalidCredentialsException())
            }
            return Result.success(User.of(id = account, email = account, hosts = radio.hosts).also { user.value = it })
        }

        override suspend fun signOut() {
            user.value = null
        }

        companion object {
            const val DEMO_EMAIL = "demo@radio.app"
            val DEMO_HOST_EMAIL = SimulatedStation.ELISE.email
            const val DEMO_PASSWORD = "demo123"
            private val DEMO_ACCOUNTS = setOf(DEMO_EMAIL, DEMO_HOST_EMAIL)
            const val LISTENER_SHORTCUT = "hoerer"
            const val HOST_SHORTCUT = "moderator"
            private val SHORTCUTS = mapOf(LISTENER_SHORTCUT to DEMO_EMAIL, HOST_SHORTCUT to DEMO_HOST_EMAIL)
            private const val SIMULATED_LATENCY_MS = 500L
        }
    }
