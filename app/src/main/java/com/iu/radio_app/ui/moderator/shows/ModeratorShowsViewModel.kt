
package com.iu.radio_app.ui.moderator.shows

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.data.auth.AuthRepository
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ModeratorShowsViewModel @Inject constructor(
    authRepository: AuthRepository,
    radioRepository: RadioRepository,
    ratingRepository: RatingRepository,
) : ViewModel() {

    private val state = MutableStateFlow(ModeratorShowsUiState())
    val uiState: StateFlow<ModeratorShowsUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser
                .flatMapLatest { user ->
                    val hostId = user?.hostId
                    if (hostId == null) {
                        flowOf(emptyList())
                    } else {
                        radioRepository.showsOf(hostId)
                    }
                }
                .flatMapLatest { shows ->
                    val targets = shows.map { RatingTarget.Show(it.id) }.toSet()

                    ratingRepository.summaries(targets).map { summaries ->
                        shows.map { show ->
                            ModeratorShowItem(
                                show = show,
                                summary = summaries[RatingTarget.Show(show.id)]
                                    ?: RatingSummary(emptyMap()),
                            )
                        }
                    }
                }
                .collect { shows ->
                    state.update { it.copy(shows = shows) }
                }
        }
    }

    fun onSortChange(sort: ShowSort) {
        state.update { it.copy(sort = sort) }
    }
}
