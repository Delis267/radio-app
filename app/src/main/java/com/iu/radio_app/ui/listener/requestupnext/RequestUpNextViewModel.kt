package com.iu.radio_app.ui.listener.requestupnext

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.songrequest.SongRequestWatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** Zeigt app-weit einen Banner, sobald ein eigener Wunsch als Nächstes läuft. Gilt unabhängig vom Benachrichtigungs-Schalter. */
@HiltViewModel
class RequestUpNextViewModel
    @Inject
    constructor(
        watcher: SongRequestWatcher,
    ) : ViewModel() {
        private val state = MutableStateFlow(RequestUpNextUiState())
        val uiState: StateFlow<RequestUpNextUiState> = state.asStateFlow()

        private var hideJob: Job? = null

        init {
            viewModelScope.launch {
                // Ein neuer Wunsch ersetzt den angezeigten und startet die Anzeigedauer neu
                watcher.upcoming.collect { request ->
                    state.value = RequestUpNextUiState(request.track)
                    hideJob?.cancel()
                    hideJob =
                        viewModelScope.launch {
                            delay(VISIBLE_DURATION)
                            state.value = RequestUpNextUiState()
                        }
                }
            }
        }

        fun onDismiss() {
            hideJob?.cancel()
            state.value = RequestUpNextUiState()
        }

        companion object {
            val VISIBLE_DURATION = 5.seconds
        }
    }
