package com.iu.radio_app.ui.moderator.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.auth.AuthRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.data.summary.ModerationSummaryRepository
import com.iu.radio_app.model.ModerationSummary
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Bewertungen, Kommentare und KI-Zusammenfassung zur Moderation der angemeldeten Person. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ModeratorProfileViewModel
    @Inject
    constructor(
        authRepository: AuthRepository,
        ratingRepository: RatingRepository,
        private val summaryRepository: ModerationSummaryRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(ModeratorProfileUiState())
        val uiState: StateFlow<ModeratorProfileUiState> = state.asStateFlow()

        // Moderation der angemeldeten Person, `null` ohne Anmeldung als Moderation
        private var hostId: String? = null

        init {
            viewModelScope.launch {
                authRepository.currentUser
                    .flatMapLatest { user ->
                        val id = user?.hostId
                        hostId = id
                        if (id == null) {
                            flowOf(Loaded(RatingSummary.EMPTY, emptyList(), null))
                        } else {
                            combine(
                                ratingRepository.summary(RatingTarget.Moderation(id)),
                                ratingRepository.comments(id),
                                summaryRepository.summary(id),
                                ::Loaded,
                            )
                        }
                    }.collect { loaded ->
                        state.update {
                            it.copy(loaded = true, summary = loaded.summary, comments = loaded.comments, aiSummary = loaded.aiSummary)
                        }
                    }
            }
        }

        /** Schaltet zwischen Datum und Rating um. */
        fun onToggleSort() =
            state.update {
                it.copy(sort = if (it.sort == CommentSort.DATE) CommentSort.RATING else CommentSort.DATE)
            }

        /** Kehrt die Richtung um, sie bleibt beim Wechsel des Kriteriums erhalten. */
        fun onToggleDirection() = state.update { it.copy(ascending = !it.ascending) }

        /**
         * Tab wurde geöffnet: Sobald die Kommentare geladen sind, einmal zusammenfassen, falls es neue gibt.
         * Kommentare, die bei offenem Tab dazukommen, fließen erst beim nächsten Öffnen ein (spart Anfragen).
         */
        fun onOpened() {
            viewModelScope.launch {
                state.first { it.loaded }
                onSummarize()
            }
        }

        /** Fasst die Kommentare per KI zusammen, nach einem Fehler auch per Button. Nur möglich, wenn [ModeratorProfileUiState.canSummarize]. */
        fun onSummarize() {
            val current = state.value
            val id = hostId ?: return
            if (!current.canSummarize) return
            state.update { it.copy(summarizing = true, summaryFailed = false) }
            viewModelScope.launch {
                val result = summaryRepository.summarize(id, current.comments)
                // Die neue Zusammenfassung kommt über summaryRepository.summary in den Zustand
                state.update { it.copy(summarizing = false, summaryFailed = result.isFailure) }
            }
        }

        private data class Loaded(
            val summary: RatingSummary,
            val comments: List<Rating>,
            val aiSummary: ModerationSummary?,
        )
    }
