package com.iu.radio_app.ui.moderator.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.data.songrequest.SongRequestRepository
import com.iu.radio_app.model.RatingTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ModeratorLiveViewModel
    @Inject
    constructor(
        radioRepository: RadioRepository,
        private val ratingRepository: RatingRepository,
        songRequestRepository: SongRequestRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(ModeratorLiveUiState())
        val uiState: StateFlow<ModeratorLiveUiState> = state.asStateFlow()

        init {
            viewModelScope.launch {
                radioRepository.currentShow.collectLatest { show ->
                    state.update { it.copy(show = show) }
                    if (show != null) {
                        coroutineScope {
                            launch {
                                ratingRepository.summary(RatingTarget.Show(show.id)).collect { summary ->
                                    state.update { it.copy(showRatingSummary = summary) }
                                }
                            }
                            launch {
                                ratingRepository.summary(RatingTarget.Moderation(show.host.id)).collect { summary ->
                                    state.update { it.copy(hostRatingSummary = summary) }
                                }
                            }
                        }
                    }
                }
            }
            viewModelScope.launch {
                songRequestRepository.requestedTracks.collect { tracks ->
                    state.update { it.copy(topRequests = tracks.take(3)) }
                }
            }
        }
    }
