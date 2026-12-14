
package com.iu.radio_app.ui.listener.show

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.iu.radio_app.MainDispatcherRule
import com.iu.radio_app.R
import com.iu.radio_app.data.radio.FakeRadioRepository
import com.iu.radio_app.data.radio.stoppedStation
import com.iu.radio_app.data.rating.FakeRatingRepository
import com.iu.radio_app.model.RatingTarget
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ShowViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // Gestoppter Sender: Beim Programmstart läuft Elises Sendung, und dabei bleibt es
    private val station = stoppedStation()
    private val ratings = FakeRatingRepository()
    private val target = RatingTarget.Show(station.currentShow.value.id)

    private lateinit var viewModel: ShowViewModel

    @Before
    fun setUp() {
        viewModel = ShowViewModel(station, ratings)
    }

    @Test
    fun `aktuelle Sendung wird geladen`() {
        assertThat(viewModel.uiState.value.show)
            .isEqualTo(station.currentShow.value)
    }

    @Test
    fun `Sternauswahl speichert noch keine Bewertung`() = runTest {
        viewModel.onRate(4)

        assertThat(viewModel.uiState.value.rating).isEqualTo(4)
        assertThat(ratings.myRating(target).first()).isNull()
    }

    @Test
    fun `Bewertung wird beim Absenden gespeichert`() = runTest {
        viewModel.onRate(5)
        viewModel.submitRating()

        assertThat(ratings.myRating(target).first()?.stars).isEqualTo(5)
        assertThat(viewModel.uiState.value.message)
            .isEqualTo(R.string.show_rating_saved)
    }

    @Test
    fun `erneute Bewertung ersetzt die vorherige`() = runTest {
        viewModel.onRate(3)
        viewModel.submitRating()

        viewModel.onRate(5)
        viewModel.submitRating()

        assertThat(ratings.myRating(target).first()?.stars).isEqualTo(5)
        assertThat(ratings.summary(target).first().count).isEqualTo(1)
    }

    @Test
    fun `Erfolgsmeldung kann zurueckgesetzt werden`() {
        viewModel.onRate(4)
        viewModel.submitRating()
        viewModel.onMessageShown()

        assertThat(viewModel.uiState.value.message).isNull()
    }

    @Test
    fun `scheitert das Speichern, kommt die Fehlermeldung und Absenden geht wieder`() {
        ratings.fail = true
        viewModel.onRate(4)

        viewModel.submitRating()

        assertThat(viewModel.uiState.value.message).isEqualTo(R.string.show_rating_failed)
        assertThat(viewModel.uiState.value.canSubmit).isTrue()
    }

    @Test
    fun `waehrend gespeichert wird, ist Absenden gesperrt`() {
        ratings.pending = CompletableDeferred()
        viewModel.onRate(4)

        viewModel.submitRating()
        viewModel.submitRating()

        assertThat(viewModel.uiState.value.canSubmit).isFalse()
        ratings.pending?.complete(Unit)
        assertThat(ratings.calls).isEqualTo(1)
    }

    @Test
    fun `wechselt die Sendung, beginnen Playlist und Bewertung leer`() {
        val radio = FakeRadioRepository()
        val other = radio.current.value!!.copy(id = "andere-sendung")
        val viewModel = ShowViewModel(radio, ratings)
        viewModel.onRate(4)

        radio.current.value = other

        assertThat(viewModel.uiState.value.show).isEqualTo(other)
        assertThat(viewModel.uiState.value.rating).isNull()
    }
}

