package com.iu.radio_app.ui.navigation

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.data.auth.FakeAuthRepository
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class SessionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `ohne Anmeldung wird der Login gezeigt`() {
        val viewModel = SessionViewModel(FakeAuthRepository())

        assertThat(viewModel.session.value).isEqualTo(Session.SignedOut)
    }

    @Test
    fun `Hoerer sehen nach der Anmeldung die Hoerer-Tabs`() =
        runTest {
            val repository = FakeAuthRepository(validEmail = "test@radio.app", validPassword = "passwort")
            val viewModel = SessionViewModel(repository)

            repository.signIn("test@radio.app", "passwort")

            assertThat(viewModel.session.value).isEqualTo(Session.Listener)
        }

    @Test
    fun `Moderation sieht nach der Anmeldung die Moderations-Tabs`() =
        runTest {
            val repository = FakeAuthRepository(validEmail = "elise@radio-app.test", validPassword = "passwort", hostId = "elise-mueller")
            val viewModel = SessionViewModel(repository)

            repository.signIn("elise@radio-app.test", "passwort")

            assertThat(viewModel.session.value).isEqualTo(Session.Host)
        }

    @Test
    fun `nach dem Abmelden wird wieder der Login gezeigt`() =
        runTest {
            val repository = FakeAuthRepository(validEmail = "test@radio.app", validPassword = "passwort")
            val viewModel = SessionViewModel(repository)
            repository.signIn("test@radio.app", "passwort")

            viewModel.signOut()
            advanceUntilIdle()

            assertThat(viewModel.session.value).isEqualTo(Session.SignedOut)
        }
}
