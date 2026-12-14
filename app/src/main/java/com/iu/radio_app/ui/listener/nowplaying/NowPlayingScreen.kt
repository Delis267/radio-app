package com.iu.radio_app.ui.listener.nowplaying

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.PlayedTrack
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.components.CoverImage
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroSupportingText
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.LiveTag
import com.iu.radio_app.ui.components.MessageSnackbar
import com.iu.radio_app.ui.components.OutlinedSection
import com.iu.radio_app.ui.components.PrimaryButton
import com.iu.radio_app.ui.components.ScreenWithBottomSection
import com.iu.radio_app.ui.components.StarRating
import com.iu.radio_app.ui.theme.RadioappTheme
import kotlin.time.Instant

/** Verbindet den Bildschirm „Jetzt läuft“ mit dem ViewModel und zeigt dessen Rückmeldungen als Snackbar an. */
@Composable
fun NowPlayingRoute(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    onNavigateToSongRequest: () -> Unit = {},
    viewModel: NowPlayingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MessageSnackbar(state.message, snackbarHostState, onShown = viewModel::onMessageShown)
    NowPlayingScreen(
        state = state,
        onRate = viewModel::onRate,
        onSubmitRating = viewModel::submitRating,
        onSongRequestClick = onNavigateToSongRequest,
        modifier = modifier,
    )
}

/** Zustandslos: zeigt nur [state] an und meldet Eingaben nach oben. */
@Composable
fun NowPlayingScreen(
    state: NowPlayingUiState,
    onRate: (Int) -> Unit,
    onSubmitRating: () -> Unit,
    onSongRequestClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenWithBottomSection(
        bottom = {
            Text(
                text = stringResource(R.string.now_playing_bottom_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.now_playing_bottom_subtitle),
                style = MaterialTheme.typography.bodyMedium,
            )
            PrimaryButton(
                text = stringResource(R.string.now_playing_bottom_button),
                onClick = onSongRequestClick,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        modifier = modifier,
    ) {
        state.playedTrack?.track?.let { track ->
            NowPlayingHeader(track = track)
        } ?: EmptyHeader()

        SongRatingSection(
            state = state,
            onRate = onRate,
            onSubmitRating = onSubmitRating,
        )
    }
}

@Composable
private fun NowPlayingHeader(
    track: Track,
    modifier: Modifier = Modifier,
) {
    HeroContainer(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(end = 16.dp),
            ) {
                LiveTag(text = stringResource(R.string.now_playing_live_tag))
                Spacer(Modifier.height(12.dp))
                HeroTitle(title = track.title, showLine = true)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                )
                val albumInfo =
                    listOfNotNull(
                        track.album?.let { stringResource(R.string.now_playing_album_label, it) },
                        track.releaseYear?.toString(),
                    ).joinToString(" | ")
                if (albumInfo.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    HeroSupportingText(albumInfo)
                }
            }
            CoverImage(track.coverUrl, modifier = Modifier.size(130.dp), iconSize = 48.dp)
        }
    }
}

@Composable
private fun EmptyHeader(modifier: Modifier = Modifier) {
    HeroContainer(modifier = modifier) {
        LiveTag(text = stringResource(R.string.now_playing_live_tag))
        Spacer(Modifier.height(12.dp))
        HeroTitle(title = stringResource(R.string.now_playing_no_track), showLine = true)
    }
}

@Composable
private fun SongRatingSection(
    state: NowPlayingUiState,
    onRate: (Int) -> Unit,
    onSubmitRating: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 32.dp),
    ) {
        Text(
            text = stringResource(R.string.now_playing_current_song),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedSection {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.now_playing_rate_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                StarRating(
                    rating = state.rating,
                    onRate = onRate,
                )
                PrimaryButton(
                    text = stringResource(R.string.now_playing_rate_submit),
                    onClick = onSubmitRating,
                    enabled = state.rating != null && state.playedTrack != null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun NowPlayingScreenPreview() {
    val track = Track("1", "Orange", "Marvin Mellow, Robina", "Best of", 2025, null)
    RadioappTheme {
        NowPlayingScreen(
            state = NowPlayingUiState(playedTrack = PlayedTrack(track, Instant.parse("2026-11-21T08:00:00Z")), rating = 4),
            onRate = {},
            onSubmitRating = {},
            onSongRequestClick = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun NowPlayingScreenNoTrackPreview() {
    RadioappTheme { NowPlayingScreen(state = NowPlayingUiState(), onRate = {}, onSubmitRating = {}, onSongRequestClick = {}) }
}
