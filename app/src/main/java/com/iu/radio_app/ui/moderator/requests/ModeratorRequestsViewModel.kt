package com.iu.radio_app.ui.moderator.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.songrequest.SongRequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Songwünsche aller Hörer:innen für die Moderation, live aktualisiert. */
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
        }

        /** Schaltet zwischen Häufigkeit und Datum um, die Anzahl sichtbarer Einträge bleibt. */
        fun onToggleSort() =
            state.update {
                it.copy(sort = if (it.sort == RequestSort.FREQUENCY) RequestSort.DATE else RequestSort.FREQUENCY)
            }

        fun onShowMore() = state.update { it.copy(visibleCount = it.visibleCount + ModeratorRequestsUiState.PAGE_SIZE) }
    }
