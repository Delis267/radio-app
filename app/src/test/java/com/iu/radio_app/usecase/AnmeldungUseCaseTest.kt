package com.iu.radio_app.usecase

import com.iu.radio_app.R
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Use Cases „Anmelden“, „Aktuellen Titel anzeigen“ und „Abmelden“. */
@HiltAndroidTest
class AnmeldungUseCaseTest : UseCaseTest() {
    @Test
    fun `Hoererin meldet sich an, sieht den aktuellen Titel und meldet sich ab`() {
        // Angenommen, niemand ist angemeldet
        sieht(R.string.login_email_label)

        // Wenn
        meldeHoererAn()

        // Dann
        sieht("Bohemian Rhapsody")
        sieht("Queen")
        sieht("Album: A Night at the Opera | 1975")

        // Wenn
        meldeAb()

        // Dann
        sieht(R.string.login_email_label)
        siehtNicht("Bohemian Rhapsody")
    }

    @Test
    fun `Mit falschem Passwort kommt niemand in die App`() {
        // Wenn
        meldeAn("demo@radio.app", "falsch")

        // Dann
        sieht(R.string.login_error_invalid_credentials)
        siehtNicht(R.string.sign_out)
    }
}
