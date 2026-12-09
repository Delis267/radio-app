package com.iu.radio_app.usecase

import com.iu.radio_app.R
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Use Cases der Moderation: Bewertungen der eigenen Moderation und der eigenen Sendungen einsehen. */
@HiltAndroidTest
class ModerationUseCaseTest : UseCaseTest() {
    @Test
    fun `Moderatorin sieht die Bewertung, die eine Hoererin gerade abgegeben hat`() {
        // Angenommen, eine Hörerin hat Elise bewertet
        meldeHoererAn()
        oeffneTab(R.string.nav_host)
        waehleSterne(4)
        gibEin(R.string.host_feedback_opinion, "Bitte mehr Musik aus den Achtzigern")
        tippeAuf(R.string.host_feedback_submit)
        sieht(R.string.host_thanks_title)
        meldeAb()

        // Wenn
        meldeModerationAn()
        oeffneTab(R.string.nav_moderator_profile)

        // Dann: 20 Beispielbewertungen aus dem Stub und die neue
        sieht(R.string.moderator_profile_title)
        sieht("21 Stimmen")
        siehtInListe("Bitte mehr Musik aus den Achtzigern")
    }

    @Test
    fun `Moderatorin sieht ihre Sendungen mit Stimmen`() {
        // Angenommen
        meldeModerationAn()

        // Wenn
        oeffneTab(R.string.nav_moderator_shows)

        // Dann
        sieht("Sendung mit Elise")
        sieht("· 9 Stimmen")
    }

    @Test
    fun `Moderatorin hat andere Bereiche als Hoererinnen`() {
        // Wenn
        meldeModerationAn()

        // Dann
        sieht(R.string.nav_moderator_requests)
        siehtNicht(R.string.nav_song_request)
    }
}
