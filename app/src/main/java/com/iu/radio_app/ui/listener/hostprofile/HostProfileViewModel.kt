package com.iu.radio_app.ui.listener.hostprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iu.radio_app.R
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HostProfileViewModel
    @Inject
    constructor(
        radioRepository: RadioRepository,
        private val ratingRepository: RatingRepository,
    ) : ViewModel() {
        private val state = MutableStateFlow(HostProfileUiState())
        val uiState: StateFlow<HostProfileUiState> = state.asStateFlow()

        // Wer gerade moderiert. Angezeigt wird er erst, wenn der Nutzer nicht mehr bewertet (showLatestHost).
        private var latestHost: Host? = null

        // Nur für die Sperre nötig, der Screen braucht den Wert nicht zurück
        private var opinionFocused = false

        // Dankeskarte bleibt nach dem Absenden mindestens CARD_HOLD stehen
        private var holdingCard = false

        // Gespeicherte Bewertung der angezeigten Moderation, Grundlage für Dankeskarte und „Meinung ändern“
        private var savedRating: Rating? = null

        // Nutzer ändert seine Bewertung: die gespeicherte Bewertung darf das Formular nicht durch die Dankeskarte ersetzen
        private var editing = false

        init {
            viewModelScope.launch {
                radioRepository.currentShow.collect { show ->
                    latestHost = show?.host
                    showLatestHost()
                }
            }
            viewModelScope.launch {
                state
                    .map { it.host?.id }
                    .distinctUntilChanged()
                    .flatMapLatest { hostId -> hostId?.let { ratingRepository.myRating(RatingTarget.Moderation(it)) } ?: flowOf(null) }
                    .collect(::onSavedRating)
            }
        }

        /** Wählt nur aus, abgeschickt wird mit [submit]. */
        fun onRate(stars: Int) = state.update { it.copy(rating = stars) }

        /** Übernimmt höchstens [MAX_OPINION_LENGTH] Zeichen, das Feld lässt deshalb keine weitere Eingabe zu. */
        fun onOpinionChange(opinion: String) {
            state.update { it.copy(opinion = opinion.take(MAX_OPINION_LENGTH)) }
            showLatestHost()
        }

        fun onOpinionFocusChange(focused: Boolean) {
            opinionFocused = focused
            showLatestHost()
        }

        /**
         * Schickt Sterne und Kommentar ab. Ohne Sterne oder während des Sendens passiert nichts.
         * Pro Moderation gibt es höchstens eine Bewertung, erneutes Absenden ersetzt sie (RatingRepository.rate).
         */
        fun submit() {
            val current = state.value
            if (current.sending) return
            val host = current.host ?: return
            val stars = current.rating ?: return
            val comment = current.opinion.trim().ifEmpty { null }
            state.update { it.copy(sending = true) }
            viewModelScope.launch {
                ratingRepository
                    .rate(RatingTarget.Moderation(host.id), stars, comment)
                    .onSuccess {
                        // Das Textfeld verschwindet mit der Karte und meldet seinen Fokusverlust nicht mehr zuverlässig
                        opinionFocused = false
                        editing = false
                        holdingCard = true
                        state.update { it.copy(sending = false, submitted = true) }
                        delay(CARD_HOLD)
                        holdingCard = false
                    }.onFailure { state.update { it.copy(sending = false, message = R.string.host_rating_failed) } }
                showLatestHost()
            }
        }

        /** Öffnet das Formular wieder, vorausgefüllt mit der gespeicherten Bewertung. */
        fun onChangeOpinion() {
            val saved = savedRating ?: return
            if (state.value.sending) return
            editing = true
            state.update { it.copy(submitted = false, rating = saved.stars, opinion = saved.comment.orEmpty()) }
        }

        fun onMessageShown() = state.update { it.copy(message = null) }

        /**
         * Wer die angezeigte Moderation schon bewertet hat, sieht dauerhaft die Dankeskarte statt des Formulars.
         * Ohne Bewertung kommt das Formular zurück: Firestore liefert erst den lokalen Cache, dann den Stand des Servers,
         * und dort kann die Bewertung gelöscht oder abgelehnt sein.
         */
        private fun onSavedRating(rating: Rating?) {
            savedRating = rating
            if (editing) return
            state.update {
                when {
                    rating == null -> it.copy(submitted = false)
                    it.host != null && rating.target == RatingTarget.Moderation(it.host.id) -> it.copy(submitted = true)
                    else -> it
                }
            }
        }

        /**
         * Zeigt [latestHost], solange der Nutzer nicht gerade den angezeigten bewertet.
         * Ein anderer Moderator (andere ID) bekommt ein leeres Formular, damit Eingaben nie beim falschen landen.
         * Hat der Nutzer ihn schon bewertet, ersetzt [onSavedRating] das Formular gleich durch die Dankeskarte.
         */
        private fun showLatestHost() {
            val current = state.value
            val busy = if (current.submitted) holdingCard else current.opinion.isNotEmpty() || opinionFocused || current.sending
            when {
                current.host?.id == latestHost?.id -> state.update { it.copy(host = latestHost) }
                busy -> Unit
                else -> {
                    // Neuer Moderator: leeres Formular, nicht mehr im Bearbeiten-Modus
                    editing = false
                    state.value = HostProfileUiState(host = latestHost)
                }
            }
        }

        companion object {
            // Gleiche Grenze in firestore.rules (comment.size() <= 800), bei Änderung beide anpassen
            const val MAX_OPINION_LENGTH = 800

            val CARD_HOLD = 30.seconds
        }
    }
