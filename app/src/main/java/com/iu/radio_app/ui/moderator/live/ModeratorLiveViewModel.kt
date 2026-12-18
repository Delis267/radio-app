package com.iu.radio_app.ui.moderator.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.auth.AuthRepository
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.data.songrequest.SongRequestRepository
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Live-Ansicht der Moderation: die laufende Sendung des Senders, egal wer sie moderiert,
 * dazu immer die eigenen Bewertungen der angemeldeten Person und die meistgewünschten Titel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ModeratorLiveViewModel
    @Inject
    constructor(
        authRepository: AuthRepository,
        radioRepository: RadioRepository,
        ratingRepository: RatingRepository,
        songRequestRepository: SongRequestRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(ModeratorLiveUiState())
        val uiState: StateFlow<ModeratorLiveUiState> = state.asStateFlow()

        init {
            viewModelScope.launch {
                radioRepository.currentShow.collect { show -> state.update { it.copy(show = show) } }
            }
            viewModelScope.launch {
                authRepository.currentUser
                    .flatMapLatest { user ->
                        val hostId = user?.hostId
                        if (hostId == null) {
                            flowOf(RatingSummary.EMPTY to RatingSummary.EMPTY)
                        } else {
                            combine(
                                ownShowsSummary(radioRepository, ratingRepository, hostId),
                                ratingRepository.summary(RatingTarget.Moderation(hostId)),
                            ) { shows, moderation -> shows to moderation }
                        }
                    }.collect { (shows, moderation) ->
                        state.update { it.copy(showsRatingSummary = shows, hostRatingSummary = moderation) }
                    }
            }
            viewModelScope.launch {
                songRequestRepository.requestedTracks.collect { tracks ->
                    state.update { it.copy(topRequests = tracks.take(ModeratorLiveUiState.TOP_REQUESTS)) }
                }
            }
        }

        /** Alle Bewertungen aller Sendungen von [hostId] zusammen, der Durchschnitt gilt damit über alle eigenen Sendungen. */
        private fun ownShowsSummary(
            radio: RadioRepository,
            ratings: RatingRepository,
            hostId: String,
        ): Flow<RatingSummary> =
            radio
                .showsOf(hostId)
                .flatMapLatest { shows -> ratings.summaries(shows.map { RatingTarget.Show(it.id) }.toSet()) }
                .map { summaries -> summaries.values.fold(RatingSummary.EMPTY, RatingSummary::plus) }
    }
