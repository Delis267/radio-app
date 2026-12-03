package com.iu.radio_app.usecase

import com.iu.radio_app.R
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Use Cases der Hörer:innen: Sendung ansehen und bewerten, Moderation bewerten, Song wünschen. */
@HiltAndroidTest
class HoererUseCaseTest : UseCaseTest() {
    @Test
    fun `Hoererin sieht die Sendung mit den gespielten Titeln und bewertet sie`() {
        // Angenommen
        meldeHoererAn()

        // Wenn
        oeffneTab(R.string.nav_show)

        // Dann
        sieht("Sendung mit Elise")
        sieht(R.string.show_playlist_title)
        sieht("Bohemian Rhapsody")

        // Wenn
        waehleSterne(4)
        tippeAuf(R.string.show_rate_submit)

        // Dann
        sieht(R.string.show_rating_saved)
    }

    @Test
    fun `Hoererin wuenscht sich einen Song und findet ihn bei ihren offenen Wuenschen`() {
        // Angenommen
        meldeHoererAn()
        oeffneTab(R.string.nav_song_request)
        sieht(R.string.song_request_no_open_requests)

        // Wenn
        gibEin(R.string.song_request_search_placeholder, "Nena")
        tippeAuf("99 Luftballons")

        // Dann
        sieht(R.string.song_request_sent)

        // Wenn
        tippeAuf(R.string.song_request_back)

        // Dann
        sieht(R.string.song_request_open_requests)
        sieht("99 Luftballons")
        siehtNicht(R.string.song_request_no_open_requests)
    }

    @Test
    fun `Hoererin bewertet die Moderation und aendert danach ihre Meinung`() {
        // Angenommen
        meldeHoererAn()
        oeffneTab(R.string.nav_host)
        sieht("Elise Müller")

        // Wenn
        waehleSterne(2)
        gibEin(R.string.host_feedback_opinion, "Zu schnell")
        tippeAuf(R.string.host_feedback_submit)

        // Dann
        sieht(R.string.host_thanks_title)

        // Wenn
        tippeAuf(R.string.host_change_opinion)

        // Dann ist das Formular mit der bisherigen Meinung ausgefüllt
        sieht("Zu schnell")

        // Wenn
        waehleSterne(5)
        gibEin(R.string.host_feedback_opinion, "Jetzt perfekt")
        tippeAuf(R.string.host_feedback_submit)

        // Dann
        sieht(R.string.host_thanks_title)

        // Und die Moderation sieht nur die neue Meinung, nicht zwei Bewertungen (20 Beispiele aus dem Stub und diese)
        meldeAb()
        meldeModerationAn()
        oeffneTab(R.string.nav_moderator_profile)
        sieht("21 Stimmen")
        siehtInListe("Jetzt perfekt")
    }
}
