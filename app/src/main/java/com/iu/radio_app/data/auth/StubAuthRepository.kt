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
            if (email !in DEMO_ACCOUNTS || password != DEMO_PASSWORD) {
                return Result.failure(InvalidCredentialsException())
            }
            return Result.success(User.of(id = email, email = email, hosts = radio.hosts).also { user.value = it })
        }

        override suspend fun signOut() {
            user.value = null
        }

        companion object {
            const val DEMO_EMAIL = "demo@radio.app"
            val DEMO_HOST_EMAIL = SimulatedStation.ELISE.email
            const val DEMO_PASSWORD = "demo123"
            private val DEMO_ACCOUNTS = setOf(DEMO_EMAIL, DEMO_HOST_EMAIL)
            private const val SIMULATED_LATENCY_MS = 500L
        }
    }
