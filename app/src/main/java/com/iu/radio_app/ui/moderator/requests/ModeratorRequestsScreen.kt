package com.iu.radio_app.ui.moderator.requests

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.TrackRow
import com.iu.radio_app.ui.theme.RadioappTheme
import kotlin.time.Instant

@Composable
fun ModeratorRequestsRoute(
    modifier: Modifier = Modifier,
    viewModel: ModeratorRequestsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ModeratorRequestsScreen(
        state = state,
        onToggleSort = viewModel::onToggleSort,
        onShowMore = viewModel::onShowMore,
        modifier = modifier,
    )
}

/** Songwünsche aller Hörer:innen als Rangliste (Figma `Moderation_02_Wuensche`). Die Vorschläge kommen später dazu. */
@Composable
fun ModeratorRequestsScreen(
    state: ModeratorRequestsUiState,
    onToggleSort: () -> Unit,
    onShowMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()),
    ) {
        HeroContainer { HeroTitle(stringResource(R.string.moderator_requests_title)) }
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.moderator_requests_all),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                SortChip(state.sort, onToggleSort)
            }
            Spacer(Modifier.height(8.dp))
            if (state.tracks.isEmpty()) {
                Text(
                    stringResource(R.string.moderator_requests_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                return@Column
            }
            // Liste ist kurz und steht in einem scrollenden Screen, daher Column statt LazyColumn
            state.visibleTracks.forEachIndexed { index, requested ->
                key(requested.track.id) {
                    RankedRow(requested, rank = index + 1)
                    HorizontalDivider()
                }
            }
            if (state.hasMore) {
                TextButton(onClick = onShowMore, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)) {
                    Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.moderator_requests_show_more))
                }
            }
        }
    }
}

/** Ein Titel mit Platz und Anzahl der Wünsche. Antippen macht nichts. */
@Composable
private fun RankedRow(
    requested: RequestedTrack,
    rank: Int,
) {
    TrackRow(requested.track, rank = rank, modifier = Modifier.padding(vertical = 14.dp)) {
        Column(horizontalAlignment = Alignment.End) {
            Text(requested.requestCount.toString(), style = MaterialTheme.typography.titleLarge)
            Text(
                pluralStringResource(R.plurals.moderator_requests_count, requested.requestCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// TODO: Nach dem Merge von PR #75 mit dem Datum-Button aus ModeratorProfileScreen zu einer Komponente zusammenführen
/** Zeigt die aktuelle Sortierung, Antippen schaltet direkt auf die andere um. */
@Composable
private fun SortChip(
    sort: RequestSort,
    onToggle: () -> Unit,
) {
    OutlinedButton(
        onClick = onToggle,
        modifier = Modifier.height(36.dp),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(
            stringResource(
                if (sort == RequestSort.FREQUENCY) R.string.moderator_requests_sort_frequency else R.string.moderator_requests_sort_date,
            ),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            painterResource(R.drawable.ic_sort),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ModeratorRequestsScreenPreview() {
    val now = Instant.parse("2026-11-30T10:00:00Z")
    val tracks =
        (1..7).map { i ->
            RequestedTrack(Track("t$i", "Titel $i", "Interpret $i", null, null, null), requestCount = 8 - i, lastRequestedAt = now)
        }
    RadioappTheme { ModeratorRequestsScreen(ModeratorRequestsUiState(tracks = tracks), onToggleSort = {}, onShowMore = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ModeratorRequestsScreenEmptyPreview() {
    RadioappTheme { ModeratorRequestsScreen(ModeratorRequestsUiState(), onToggleSort = {}, onShowMore = {}) }
}
