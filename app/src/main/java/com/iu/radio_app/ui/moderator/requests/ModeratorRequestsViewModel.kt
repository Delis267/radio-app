package com.iu.radio_app.ui.moderator.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.R
import com.iu.radio_app.data.songrequest.SongRequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineStart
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
        private val songRequestRepository: SongRequestRepository,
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

        /**
         * Blendet einen weggewischten Vorschlag aus und bietet in der Snackbar „Rückgängig“ an.
         * Gelöscht wird erst, wenn die Snackbar ohne „Rückgängig“ zu ist ([onRemovalConfirmed]) oder der nächste Vorschlag weggewischt wird.
         */
        fun onRemoveSuggestion(id: String) {
            state.value.pendingRemovalId?.let(::delete)
            state.update {
                it.copy(
                    removedSuggestionIds = it.removedSuggestionIds + id,
                    pendingRemovalId = id,
                    failedSuggestionId = null,
                    message = R.string.moderator_requests_suggestion_removed,
                )
            }
        }

        /** Holt den zuletzt weggewischten Vorschlag zurück, er wird nicht gelöscht. */
        fun onUndoRemove() =
            state.update {
                val id = it.pendingRemovalId ?: return@update it
                it.copy(removedSuggestionIds = it.removedSuggestionIds - id, pendingRemovalId = null)
            }

        /** Die Snackbar ist ohne „Rückgängig“ zu: Jetzt wird der weggewischte Vorschlag wirklich gelöscht. */
        fun onRemovalConfirmed() {
            state.value.pendingRemovalId?.let(::delete)
        }

        /** Löscht den Vorschlag erneut, nachdem das Löschen fehlgeschlagen ist. */
        fun onRetryDelete() {
            val id = state.value.failedSuggestionId ?: return
            state.update { it.copy(removedSuggestionIds = it.removedSuggestionIds + id, failedSuggestionId = null) }
            delete(id)
        }

        /** Bei einem Fehler erscheint der Vorschlag wieder, die Snackbar bietet „Erneut versuchen“ an. */
        private fun delete(id: String) {
            state.update { if (it.pendingRemovalId == id) it.copy(pendingRemovalId = null) else it }
            // UNDISPATCHED: Der Löschauftrag geht sofort raus, auch wenn das ViewModel beim Verlassen des Screens schon beendet ist
            viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                songRequestRepository.deleteSuggestion(id).onFailure {
                    state.update {
                        it.copy(
                            removedSuggestionIds = it.removedSuggestionIds - id,
                            failedSuggestionId = id,
                            message = R.string.moderator_requests_suggestion_delete_failed,
                        )
                    }
                }
            }
        }

        fun onMessageShown() = state.update { it.copy(message = null) }
    }
