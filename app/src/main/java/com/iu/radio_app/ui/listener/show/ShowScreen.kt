
package com.iu.radio_app.ui.listener.show

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.PlayedTrack
import com.iu.radio_app.model.Show
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.components.CoverImage
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.LiveTag
import com.iu.radio_app.ui.components.MessageSnackbar
import com.iu.radio_app.ui.components.OutlinedSection
import com.iu.radio_app.ui.components.PrimaryButton
import com.iu.radio_app.ui.components.StarRating
import com.iu.radio_app.ui.components.TrackRow
import com.iu.radio_app.ui.components.formatTime
import com.iu.radio_app.ui.theme.RadioappTheme
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Verbindet den Bildschirm „Sendung“ mit dem ViewModel und zeigt dessen Rückmeldungen als Snackbar an. */
@Composable
fun ShowRoute(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: ShowViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MessageSnackbar(state.message, snackbarHostState, onShown = viewModel::onMessageShown)
    ShowScreen(
        state = state,
        onRate = viewModel::onRate,
        onSubmitRating = viewModel::submitRating,
        modifier = modifier,
    )
}

/** Zustandslos: laufende Sendung mit Bewertung und bisher gespielten Titeln. */
@Composable
fun ShowScreen(
    state: ShowUiState,
    onRate: (Int) -> Unit,
    onSubmitRating: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .verticalScroll(rememberScrollState()),
    ) {
        ShowHeader(show = state.show, latestTrack = state.playlist.lastOrNull())
        Column(modifier = Modifier.padding(20.dp)) {
            OutlinedSection {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.show_rate_title), style = MaterialTheme.typography.titleMedium)
                    StarRating(rating = state.rating, onRate = onRate)
                    PrimaryButton(
                        text = stringResource(R.string.show_rate_submit),
                        onClick = onSubmitRating,
                        enabled = state.canSubmit,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.show_playlist_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            if (state.playlist.isEmpty()) {
                Text(stringResource(R.string.show_no_tracks), style = MaterialTheme.typography.bodyMedium)
            } else {
                // Wie bei „Songwunsch“: Trennlinie nur zwischen zwei Songs
                state.playlist.forEachIndexed { index, played ->
                    key(played.startedAt) {
                        if (index > 0) HorizontalDivider()
                        PlaylistItem(played)
                    }
                }
            }
        }
    }
}

/** Titel und Sendezeit, rechts das Cover des zuletzt gespielten Titels. */
@Composable
private fun ShowHeader(
    show: Show?,
    latestTrack: PlayedTrack?,
) {
    HeroContainer {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LiveTag(text = stringResource(R.string.show_current_tag))
                Spacer(Modifier.height(18.dp))
                HeroTitle(title = show?.title ?: stringResource(R.string.show_no_show), showLine = true)
                if (show != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.show_time_range, formatTime(show.startsAt), formatTime(show.endsAt)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            latestTrack?.let { played ->
                CoverImage(coverUrl = played.track.coverUrl, modifier = Modifier.size(124.dp), iconSize = 40.dp)
            }
        }
    }
}

@Composable
private fun PlaylistItem(played: PlayedTrack) {
    TrackRow(played.track, modifier = Modifier.padding(vertical = 16.dp)) {
        Text(
            stringResource(R.string.clock_time, formatTime(played.startedAt)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val previewHost = Host("elise", "Elise Müller", "", null, "elise@radio-app.test")
private val previewStart = Instant.parse("2026-11-21T06:00:00Z")

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ShowScreenPreview() {
    val playlist =
        listOf("Orange" to "Marvin Mellow", "The Dust" to "Licid Bird").mapIndexed { i, (title, artist) ->
            PlayedTrack(Track("t$i", title, artist, null, null, null), previewStart + (i * 4).minutes)
        }
    RadioappTheme {
        ShowScreen(
            state =
                ShowUiState(
                    show = Show("sendung-elise", "Vormittag\nmit Elise", previewHost, previewStart, previewStart + 6.hours),
                    playlist = playlist,
                    rating = 4,
                ),
            onRate = {},
            onSubmitRating = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 600)
@Composable
private fun ShowScreenNoShowPreview() {
    RadioappTheme { ShowScreen(state = ShowUiState(), onRate = {}, onSubmitRating = {}) }
}
