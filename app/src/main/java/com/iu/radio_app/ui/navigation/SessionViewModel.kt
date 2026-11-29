package com.iu.radio_app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Entscheidet, ob der Login, die App für Hörer:innen oder die App für die Moderation gezeigt wird. */
@HiltViewModel
class SessionViewModel
    @Inject
    constructor(
        private val authRepository: AuthRepository,
    ) : ViewModel() {
        val session: StateFlow<Session> =
            authRepository.currentUser
                .map { user ->
                    when {
                        user == null -> Session.SignedOut
                        user.isHost -> Session.Host
                        else -> Session.Listener
                    }
                }.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = Session.Unknown)

        fun signOut() {
            viewModelScope.launch { authRepository.signOut() }
        }
    }

sealed interface Session {
    /** Noch unbekannt, ob jemand angemeldet ist, z. B. beim Start mit Firebase. */
    data object Unknown : Session

    data object SignedOut : Session

    data object Listener : Session

    data object Host : Session
}
