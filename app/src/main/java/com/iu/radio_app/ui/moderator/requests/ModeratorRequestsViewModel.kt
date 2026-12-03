package com.iu.radio_app.ui.moderator.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.R
import com.iu.radio_app.data.songrequest.SongRequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Songwünsche und Vorschläge aller Hörer:innen für die Moderation, live aktualisiert. */
@HiltViewModel
class ModeratorRequestsViewModel
    @Inject
    constructor(
        songRequestRepository: SongRequestRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(ModeratorRequestsUiState())
        val uiState: StateFlow<ModeratorRequestsUiState> = state.asStateFlow()

        init {
            viewModelScope.launch {
                songRequestRepository.requestedTracks.collect { tracks -> state.update { it.copy(tracks = tracks) } }
            }
            viewModelScope.launch {
                songRequestRepository.allSuggestions.collect { suggestions -> state.update { it.copy(suggestions = suggestions) } }
            }
        }

        /** Schaltet zwischen Häufigkeit und Datum um, die Anzahl sichtbarer Einträge bleibt. */
        fun onToggleSort() =
            state.update {
                it.copy(sort = if (it.sort == RequestSort.FREQUENCY) RequestSort.DATE else RequestSort.FREQUENCY)
            }

        fun onShowMore() = state.update { it.copy(visibleCount = it.visibleCount + ModeratorRequestsUiState.PAGE_SIZE) }

        fun onShowMoreSuggestions() =
            state.update { it.copy(visibleSuggestionCount = it.visibleSuggestionCount + ModeratorRequestsUiState.PAGE_SIZE) }

        // TODO: Nach dem Merge von PR #75 hier im Repository löschen, bei Fehler Snackbar mit „Erneut versuchen“
        /** Blendet einen weggewischten Vorschlag aus und bietet in der Snackbar „Rückgängig“ an. */
        fun onRemoveSuggestion(id: String) =
            state.update {
                it.copy(
                    removedSuggestionIds = it.removedSuggestionIds + id,
                    lastRemovedSuggestionId = id,
                    message = R.string.moderator_requests_suggestion_removed,
                )
            }

        /** Holt den zuletzt weggewischten Vorschlag zurück. */
        fun onUndoRemove() =
            state.update {
                val id = it.lastRemovedSuggestionId ?: return@update it
                it.copy(removedSuggestionIds = it.removedSuggestionIds - id, lastRemovedSuggestionId = null)
            }

        fun onMessageShown() = state.update { it.copy(message = null) }
    }
