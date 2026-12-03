package com.iu.radio_app.ui.moderator.requests

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.SongSuggestion
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.MessageSnackbar
import com.iu.radio_app.ui.components.ScreenWithBottomSection
import com.iu.radio_app.ui.components.TrackRow
import com.iu.radio_app.ui.theme.RadioappTheme
import kotlin.time.Instant

@Composable
fun ModeratorRequestsRoute(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: ModeratorRequestsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MessageSnackbar(
        state.message,
        snackbarHostState,
        onShown = viewModel::onMessageShown,
        onRetry = viewModel::onUndoRemove,
        actionLabel = R.string.snackbar_undo,
    )
    ModeratorRequestsScreen(
        state = state,
        onToggleSort = viewModel::onToggleSort,
        onShowMore = viewModel::onShowMore,
        onRemoveSuggestion = viewModel::onRemoveSuggestion,
        onShowMoreSuggestions = viewModel::onShowMoreSuggestions,
        modifier = modifier,
    )
}

/** Songwünsche aller Hörer:innen als Rangliste, darunter im beigen Bereich die Vorschläge (Figma `Moderation_02_Wuensche`). */
@Composable
fun ModeratorRequestsScreen(
    state: ModeratorRequestsUiState,
    onToggleSort: () -> Unit,
    onShowMore: () -> Unit,
    onRemoveSuggestion: (String) -> Unit,
    onShowMoreSuggestions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenWithBottomSection(
        bottom = { SuggestionsSection(state, onRemoveSuggestion, onShowMoreSuggestions) },
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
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
                EmptyText(stringResource(R.string.moderator_requests_empty), modifier = Modifier.padding(vertical = 16.dp))
                return@Column
            }
            // Liste ist kurz und steht in einem scrollenden Screen, daher Column statt LazyColumn
            state.visibleTracks.forEachIndexed { index, requested ->
                key(requested.track.id) {
                    // Trennstrich nur zwischen Songs, unter dem letzten hängt er an „Mehr anzeigen“
                    if (index > 0) HorizontalDivider()
                    RankedRow(requested, rank = index + 1)
                }
            }
            if (state.hasMore) ShowMoreButton(onShowMore)
        }
    }
}

/** Inhalt des beigen Bereichs: Vorschläge, neueste zuerst. Nach links wischen löscht einen Vorschlag. */
@Composable
private fun ColumnScope.SuggestionsSection(
    state: ModeratorRequestsUiState,
    onRemoveSuggestion: (String) -> Unit,
    onShowMoreSuggestions: () -> Unit,
) {
    Text(stringResource(R.string.moderator_requests_suggestions), style = MaterialTheme.typography.titleMedium)
    if (!state.hasSuggestions) {
        EmptyText(stringResource(R.string.moderator_requests_no_suggestions))
        return
    }
    // Textfarbe leicht durchsichtig: dunkler als outlineVariant, der beige Hintergrund scheint durch
    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = SUGGESTION_DIVIDER_ALPHA)
    // Eigene Spalte, damit zwischen Zeilen und Trennlinien kein Abstand des Bereichs liegt
    Column {
        state.visibleSuggestions.forEachIndexed { index, suggestion ->
            // key: Nach „Rückgängig“ kommt die Zeile mit frischem Wischzustand zurück
            key(suggestion.id) {
                if (index > 0) HorizontalDivider(color = dividerColor)
                SuggestionRow(suggestion.text, onRemove = { onRemoveSuggestion(suggestion.id) })
            }
        }
        if (state.hasMoreSuggestions) ShowMoreButton(onShowMoreSuggestions, dividerColor = dividerColor)
    }
}

/** Nur von rechts nach links wischbar, dahinter erscheint ein roter Bereich mit Papierkorb. Für TalkBack gibt es die Aktion „Löschen“. */
@Composable
private fun SuggestionRow(
    text: String,
    onRemove: () -> Unit,
) {
    val deleteLabel = stringResource(R.string.moderator_requests_delete)
    SwipeToDismissBox(
        state = rememberSwipeToDismissBoxState(),
        enableDismissFromStartToEnd = false,
        onDismiss = { onRemove() },
        backgroundContent = {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.error).padding(end = 20.dp),
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = MaterialTheme.colorScheme.onError)
            }
        },
        modifier = Modifier.semantics { customActions = listOf(CustomAccessibilityAction(deleteLabel) { onRemove(); true }) },
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            modifier =
                Modifier
                    .fillMaxWidth()
                    // Deckt den roten Bereich ab, bis gewischt wird
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(vertical = 14.dp),
        )
    }
}

/** Deckkraft der Trennstriche im beigen Bereich der Vorschläge. */
private const val SUGGESTION_DIVIDER_ALPHA = 0.15f

/** „Mehr anzeigen“ mit Trennstrich darüber, der Strich unter dem letzten Eintrag gehört zum Button. */
@Composable
private fun ShowMoreButton(
    onClick: () -> Unit,
    dividerColor: Color = DividerDefaults.color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = dividerColor)
        TextButton(onClick = onClick, modifier = Modifier.padding(top = 8.dp)) {
            Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.moderator_requests_show_more))
        }
    }
}

@Composable
private fun EmptyText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, modifier = modifier)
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
    val suggestions = (1..3).map { SongSuggestion("s$it", "Vorschlag $it", now) }
    RadioappTheme {
        ModeratorRequestsScreen(
            ModeratorRequestsUiState(tracks = tracks, suggestions = suggestions),
            onToggleSort = {},
            onShowMore = {},
            onRemoveSuggestion = {},
            onShowMoreSuggestions = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ModeratorRequestsScreenEmptyPreview() {
    RadioappTheme {
        ModeratorRequestsScreen(ModeratorRequestsUiState(), onToggleSort = {}, onShowMore = {}, onRemoveSuggestion = {}, onShowMoreSuggestions = {})
    }
}
