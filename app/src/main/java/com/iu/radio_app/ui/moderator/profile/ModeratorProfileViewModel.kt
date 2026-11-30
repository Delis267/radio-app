package com.iu.radio_app.ui.moderator.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.auth.AuthRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Bewertungen und Kommentare zur Moderation der angemeldeten Person. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ModeratorProfileViewModel
    @Inject
    constructor(
        authRepository: AuthRepository,
        ratingRepository: RatingRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(ModeratorProfileUiState())
        val uiState: StateFlow<ModeratorProfileUiState> = state.asStateFlow()

        init {
            viewModelScope.launch {
                authRepository.currentUser
                    .flatMapLatest { user ->
                        val hostId = user?.hostId
                        if (hostId == null) {
                            flowOf(RatingSummary(emptyMap()) to emptyList())
                        } else {
                            combine(
                                ratingRepository.summary(RatingTarget.Moderation(hostId)),
                                ratingRepository.comments(hostId),
                            ) { summary, comments -> summary to comments }
                        }
                    }.collect { (summary: RatingSummary, comments: List<Rating>) ->
                        state.update { it.copy(loaded = true, summary = summary, comments = comments) }
                    }
            }
        }

        /** Schaltet zwischen neueste und älteste zuerst um. */
        fun onToggleOrder() =
            state.update {
                val next = if (it.order == CommentOrder.NEWEST_FIRST) CommentOrder.OLDEST_FIRST else CommentOrder.NEWEST_FIRST
                it.copy(order = next)
            }
    }
