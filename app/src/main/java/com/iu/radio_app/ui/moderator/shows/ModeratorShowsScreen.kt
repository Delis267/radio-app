package com.iu.radio_app.ui.moderator.shows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.Show
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroSupportingText
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.HostPhoto
import com.iu.radio_app.ui.components.LiveTag
import com.iu.radio_app.ui.components.SortChip
import com.iu.radio_app.ui.components.formatAverage
import com.iu.radio_app.ui.theme.RadioappTheme
import kotlin.time.Instant

@Composable
fun ModeratorShowsRoute(
    modifier: Modifier = Modifier,
    viewModel: ModeratorShowsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ModeratorShowsScreen(state = state, onToggleSort = viewModel::onToggleSort, modifier = modifier)
}

/** Zustandslos: beliebteste Sendung im Kopf, darunter alle eigenen Sendungen mit Stimmen und Durchschnitt (Figma `Moderation_03_Sendungen`). */
@Composable
fun ModeratorShowsScreen(
    state: ModeratorShowsUiState,
    onToggleSort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()),
    ) {
        BestShowHeader(state)
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 30.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.moderator_shows_title), style = MaterialTheme.typography.titleLarge)
                SortChip(
                    label =
                        stringResource(
                            if (state.sort == ShowSort.RATING) R.string.moderator_shows_rating else R.string.moderator_shows_votes,
                        ),
                    onClick = onToggleSort,
                )
            }
            Spacer(Modifier.height(8.dp))
            if (state.shows.isEmpty()) {
                Text(
                    stringResource(R.string.moderator_shows_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                // Trennlinien nur zwischen den Zeilen, unter der letzten keine
                state.sortedShows.forEachIndexed { index, item ->
                    key(item.show.id) {
                        if (index > 0) HorizontalDivider()
                        ShowTableRow(item)
                    }
                }
            }
        }
    }
}

/** Beliebteste Sendung, ohne Bewertungen die erste der Liste. */
@Composable
private fun BestShowHeader(state: ModeratorShowsUiState) {
    val best = state.topRated ?: state.sortedShows.firstOrNull()
    HeroContainer {
        LiveTag(text = stringResource(if (state.topRated != null) R.string.moderator_shows_top else R.string.moderator_shows_title))
        Spacer(Modifier.height(10.dp))
        if (best == null) {
            HeroTitle(stringResource(R.string.moderator_shows_none))
            return@HeroContainer
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                HeroTitle(title = best.show.title, showLine = true)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HeroSupportingText(formatAverage(best.summary))
                    Icon(
                        painterResource(R.drawable.ic_star_filled),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.inversePrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    HeroSupportingText(
                        stringResource(
                            R.string.moderator_shows_top_votes,
                            pluralStringResource(R.plurals.rating_votes, best.summary.count, best.summary.count),
                        ),
                    )
                }
            }
            HostPhoto(
                photoUrl = best.show.host.photoUrl,
                contentDescription = stringResource(R.string.host_photo_description, best.show.host.name),
                modifier = Modifier.size(width = 128.dp, height = 154.dp).clip(MaterialTheme.shapes.medium),
            )
        }
    }
}

@Composable
private fun ShowTableRow(item: ModeratorShowItem) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            item.show.title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Text(
            pluralStringResource(R.plurals.rating_votes, item.summary.count, item.summary.count),
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            modifier = Modifier.width(RATING_COLUMN),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Text(formatAverage(item.summary), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(8.dp))
            Icon(
                painterResource(R.drawable.ic_star_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Breite der Rating-Spalte wie in Figma, rechtsbündig. */
private val RATING_COLUMN = 80.dp

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ModeratorShowsScreenPreview() {
    val host = Host("elise-mueller", "Elise Müller", "", null, "elise@radio-app.test")
    val start = Instant.parse("2026-12-10T08:00:00Z")
    val shows =
        listOf(
            "Vormittag mit Elise" to mapOf(5 to 80, 4 to 50, 3 to 26),
            "Sunday Blues" to mapOf(5 to 1),
            "Oldies" to emptyMap(),
        ).mapIndexed { i, (title, stars) ->
            ModeratorShowItem(Show("s$i", title, host, start, start), RatingSummary(stars))
        }
    RadioappTheme { ModeratorShowsScreen(ModeratorShowsUiState(shows = shows), onToggleSort = {}) }
}

@Preview(showBackground = true, heightDp = 500)
@Composable
private fun ModeratorShowsScreenEmptyPreview() {
    RadioappTheme { ModeratorShowsScreen(ModeratorShowsUiState(), onToggleSort = {}) }
}
