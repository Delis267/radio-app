package com.iu.radio_app.ui.listener.songrequest

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.R
import com.iu.radio_app.data.notification.NotificationSettingsRepository
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.songrequest.AlreadyRequestedException
import com.iu.radio_app.data.songrequest.SongRequestRepository
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.listener.songrequest.SongRequestUiState.Companion.MIN_QUERY_LENGTH
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SongRequestViewModel
    @Inject
    constructor(
        private val radioRepository: RadioRepository,
        private val songRequestRepository: SongRequestRepository,
        private val notificationSettings: NotificationSettingsRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(SongRequestUiState())
        val uiState: StateFlow<SongRequestUiState> = state.asStateFlow()

        init {
            viewModelScope.launch {
                songRequestRepository.openRequests.collect { requests -> state.update { it.copy(openRequests = requests) } }
            }
            viewModelScope.launch {
                notificationSettings.notifyWhenRequestUpNext.collect { enabled ->
                    state.update { it.copy(notifyWhenUpNext = enabled) }
                }
            }
            viewModelScope.launch { searchWhileTyping() }
        }

        /** Live-Suche: startet nach einer kurzen Tipp-Pause, eine neue Eingabe bricht die laufende Suche ab. */
        @OptIn(FlowPreview::class)
        private suspend fun searchWhileTyping() {
            state
                .map { it.query.trim() }
                .distinctUntilChanged()
                .debounce(SEARCH_DEBOUNCE_MS)
                .collectLatest { term ->
                    if (term.length < MIN_QUERY_LENGTH) return@collectLatest
                    radioRepository
                        .search(term)
                        .onSuccess { hits ->
                            state.update {
                                when {
                                    // Eingabe hat sich während der Suche geändert, Ergebnis ist veraltet
                                    it.query.trim() != term -> it
                                    // Ohne passende Treffer gleich den Vorschlag anbieten
                                    else -> it.copy(searchResults = hits, suggestionExpanded = it.suggestionExpanded || hits.isEmpty())
                                }
                            }
                        }.onFailure { state.update { it.copy(message = R.string.song_request_search_failed) } }
                }
        }

        /** Unter [MIN_QUERY_LENGTH] Zeichen zurück zur Startansicht, sonst bleiben alte Treffer bis zu den neuen stehen. */
        fun onQueryChange(query: String) =
            state.update {
                if (query.trim().length < MIN_QUERY_LENGTH) {
                    it.copy(query = query, searchResults = null, suggestionExpanded = false)
                } else {
                    it.copy(query = query)
                }
            }

        /** Zurück-Pfeil und X im Suchfeld: Suche beenden. */
        fun onClearSearch() = onQueryChange("")

        /** Ob gerade ein Wunsch gespeichert wird. Ein zweites Tippen in der Zeit wird ignoriert, sonst käme nach dem Erfolg noch ein Fehler. */
        private var requesting = false

        /** Tippen auf einen Treffer schickt den Wunsch sofort ab. */
        fun onRequest(track: Track) {
            if (requesting) return
            requesting = true
            viewModelScope.launch {
                songRequestRepository
                    .request(track.id)
                    .also { requesting = false }
                    .onSuccess { backToStart(submitted = track) }
                    .onFailure { error ->
                        val message =
                            if (error is AlreadyRequestedException) {
                                R.string.song_request_already_requested
                            } else {
                                R.string.song_request_failed
                            }
                        state.update { it.copy(message = message) }
                    }
            }
        }

        fun onToggleSuggestion() = state.update { it.copy(suggestionExpanded = !it.suggestionExpanded) }

        /** Mehr als [SongRequestRepository.MAX_SUGGESTION_LENGTH] Zeichen lassen sich nicht eingeben */
        fun onSuggestionChange(suggestion: String) =
            state.update { it.copy(suggestion = suggestion.take(SongRequestRepository.MAX_SUGGESTION_LENGTH)) }

        /** Ob gerade ein Vorschlag gespeichert wird. Ein zweites Tippen in der Zeit würde ihn doppelt anlegen. */
        private var submittingSuggestion = false

        /** Ohne Text passiert nichts, der Button ist dann ohnehin deaktiviert. */
        fun submitSuggestion() {
            val suggestion = state.value.suggestion.trim()
            if (suggestion.isEmpty() || submittingSuggestion) return
            submittingSuggestion = true
            viewModelScope.launch {
                songRequestRepository
                    .suggest(suggestion)
                    .also { submittingSuggestion = false }
                    .onSuccess { backToStart(message = R.string.song_request_suggestion_sent) }
                    .onFailure { state.update { it.copy(message = R.string.song_request_suggestion_failed) } }
            }
        }

        fun onNotifyChange(enabled: Boolean) {
            viewModelScope.launch { notificationSettings.setNotifyWhenRequestUpNext(enabled) }
        }

        fun onMessageShown() = state.update { it.copy(message = null) }

        /** „Zurück zu deinen Songwünschen“ auf der Bestätigung: Startansicht mit dem neuen Wunsch unter den offenen. */
        fun onBackToRequests() = state.update { it.copy(submittedTrack = null) }

        private fun backToStart(
            @StringRes message: Int? = null,
            submitted: Track? = null,
        ) = state.update {
            it.copy(
                query = "",
                searchResults = null,
                suggestion = "",
                suggestionExpanded = false,
                message = message,
                submittedTrack = submitted,
            )
        }

        private companion object {
            const val SEARCH_DEBOUNCE_MS = 300L
        }
    }
