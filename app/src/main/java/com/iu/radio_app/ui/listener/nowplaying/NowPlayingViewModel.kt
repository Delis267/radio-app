package com.iu.radio_app.ui.listener.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.R
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.model.RatingTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Laufender Titel mit eigener Bewertung. Wechselt der Titel, beginnt die Bewertung leer. */
@HiltViewModel
class NowPlayingViewModel
    @Inject
    constructor(
        radioRepository: RadioRepository,
        private val ratingRepository: RatingRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(NowPlayingUiState())
        val uiState: StateFlow<NowPlayingUiState> = state.asStateFlow()

        init {
            viewModelScope.launch {
                radioRepository.nowPlaying.collectLatest { played ->
                    // Sofort den neuen Titel zeigen, sonst bliebe bis zur gespeicherten Bewertung der alte stehen
                    state.update { it.copy(playedTrack = played, rating = null) }
                    val track = played?.track ?: return@collectLatest
                    ratingRepository.myRating(RatingTarget.Song(track.id)).collect { myRating ->
                        state.update { it.copy(rating = myRating?.stars) }
                    }
                }
            }
        }

        /** Sternauswahl anpassen, gespeichert wird erst mit „Song bewerten“. Nicht während gespeichert wird. */
        fun onRate(stars: Int) {
            if (stars in 1..5 && !state.value.sending) state.update { it.copy(rating = stars) }
        }

        /** Speichert die Bewertung des laufenden Titels. Eine erneute Bewertung ersetzt die vorige. */
        fun submitRating() {
            val current = state.value
            if (!current.canSubmit) return
            val track = current.playedTrack?.track ?: return
            val stars = current.rating ?: return
            state.update { it.copy(sending = true) }
            viewModelScope.launch {
                val message =
                    ratingRepository
                        .rate(RatingTarget.Song(track.id), stars)
                        .fold(onSuccess = { R.string.now_playing_rating_saved }, onFailure = { R.string.now_playing_rating_failed })
                state.update { it.copy(sending = false, message = message) }
            }
        }

        fun onMessageShown() = state.update { it.copy(message = null) }
    }
