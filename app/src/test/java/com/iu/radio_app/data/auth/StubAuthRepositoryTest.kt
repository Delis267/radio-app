package com.iu.radio_app.data.auth

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.iu.radio_app.data.radio.SimulatedStation
import com.iu.radio_app.data.radio.stoppedStation
import kotlinx.coroutines.test.runTest
import org.junit.Test

class StubAuthRepositoryTest : AuthRepositoryContract() {
    override fun createRepository(): AuthRepository = StubAuthRepository(stoppedStation())

    override val validEmail = StubAuthRepository.DEMO_EMAIL
    override val validPassword = StubAuthRepository.DEMO_PASSWORD

    @Test
    fun `Demo-Konto der Hoerer ist keine Moderation`() =
        runTest {
            val user = createRepository().signIn(StubAuthRepository.DEMO_EMAIL, StubAuthRepository.DEMO_PASSWORD).getOrThrow()

            assertThat(user.hostId).isNull()
        }

    @Test
    fun `Demo-Konto der Moderation gehoert zu Elise`() =
        runTest {
            val user =
                createRepository().signIn(StubAuthRepository.DEMO_HOST_EMAIL, StubAuthRepository.DEMO_PASSWORD).getOrThrow()

            assertThat(user.hostId).isEqualTo(SimulatedStation.ELISE.id)
        }

    @Test
    fun `Kurzname fuer Hoerer meldet ohne echtes Passwort das Demo-Konto an`() =
        runTest {
            val user = createRepository().signIn(StubAuthRepository.LISTENER_SHORTCUT, "x").getOrThrow()

            assertThat(user.email).isEqualTo(StubAuthRepository.DEMO_EMAIL)
            assertThat(user.hostId).isNull()
        }

    @Test
    fun `Kurzname fuer Moderation meldet Elise an, Gross- und Kleinschreibung egal`() =
        runTest {
            val user = createRepository().signIn(StubAuthRepository.HOST_SHORTCUT.uppercase(), "x").getOrThrow()

            assertThat(user.hostId).isEqualTo(SimulatedStation.ELISE.id)
        }
}
