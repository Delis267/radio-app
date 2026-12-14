package com.iu.radio_app.ui.listener.requestupnext

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.components.InAppBanner
import com.iu.radio_app.ui.theme.RadioappTheme

/** Verbindet den Banner „Dein Songwunsch kommt als Nächstes“ mit dem ViewModel. Liegt über allen Tabs. */
@Composable
fun RequestUpNextRoute(
    modifier: Modifier = Modifier,
    viewModel: RequestUpNextViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RequestUpNextBanner(state = state, onDismiss = viewModel::onDismiss, modifier = modifier)
}

/** Zustandslos: schiebt den Banner von oben herein, solange [RequestUpNextUiState.track] gesetzt ist. */
@Composable
fun RequestUpNextBanner(
    state: RequestUpNextUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Letzten Titel merken, damit der Banner beim Hinausschieben nicht leer wird
    var lastTrack by remember { mutableStateOf<Track?>(null) }
    state.track?.let { lastTrack = it }
    AnimatedVisibility(
        visible = state.track != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier,
    ) {
        lastTrack?.let { track ->
            InAppBanner(
                title = stringResource(R.string.notification_request_up_next_title),
                text = stringResource(R.string.notification_request_up_next_text, track.artist, track.title),
                onDismiss = onDismiss,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RequestUpNextBannerPreview() {
    RadioappTheme {
        RequestUpNextBanner(
            state = RequestUpNextUiState(Track("1", "Bohemian Rhapsody", "Queen", null, null, null)),
            onDismiss = {},
        )
    }
}
