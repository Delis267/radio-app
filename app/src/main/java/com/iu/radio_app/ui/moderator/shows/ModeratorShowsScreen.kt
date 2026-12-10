package com.iu.radio_app.ui.moderator.shows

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.iu.radio_app.R
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.LiveTag
import java.util.Locale

@Composable
fun ModeratorShowsRoute(
    modifier: Modifier = Modifier,
    viewModel: ModeratorShowsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ModeratorShowsScreen(
        state = state,
        onSortChange = viewModel::onSortChange,
        modifier = modifier,
    )
}

@Composable
fun ModeratorShowsScreen(
    state: ModeratorShowsUiState,
    onSortChange: (ShowSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        BestShowHeader(state)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 30.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.moderator_shows_title),
                    style = MaterialTheme.typography.titleLarge,
                )

                OutlinedButton(
                    onClick = {
                        onSortChange(
                            if (state.sort == ShowSort.RATING)
                                ShowSort.VOTES
                            else
                                ShowSort.RATING
                        )
                    },
                    modifier = Modifier.height(38.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (state.sort == ShowSort.RATING)
                                R.string.moderator_shows_rating
                            else
                                R.string.moderator_shows_votes,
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

            Spacer(Modifier.height(8.dp))

            if (state.shows.isEmpty()) {
                Text(
                    text = stringResource(R.string.moderator_shows_empty),
                    modifier = Modifier.padding(vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                // Trennlinien nur zwischen den Zeilen, unter der letzten keine
                state.sortedShows.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider()
                    ShowTableRow(item)
                }
            }
        }
    }
}

@Composable
private fun BestShowHeader(state: ModeratorShowsUiState) {
    val best = state.topRated ?: state.sortedShows.firstOrNull()

    HeroContainer {
        LiveTag(
            text = stringResource(
                if (state.topRated != null) R.string.moderator_shows_top else R.string.moderator_shows_title,
            ),
        )

        Spacer(Modifier.height(10.dp))

        if (best == null) {
            HeroTitle(stringResource(R.string.moderator_shows_none))
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    HeroTitle(
                        title = best.show.title,
                        showLine = true,
                    )

                    Spacer(Modifier.height(12.dp))

                    val supporting = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = SUPPORTING_ALPHA)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = formatRating(best.summary),
                            color = supporting,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Icon(
                            painterResource(R.drawable.ic_star_filled),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.inversePrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "· " + pluralStringResource(
                                R.plurals.moderator_profile_votes,
                                best.summary.count,
                                best.summary.count,
                            ),
                            color = supporting,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                AsyncImage(
                    model = best.show.host.photoUrl,
                    contentDescription = stringResource(R.string.host_photo_description, best.show.host.name),
                    error = painterResource(
                        R.drawable.placeholder_host_photo,
                    ),
                    fallback = painterResource(
                        R.drawable.placeholder_host_photo,
                    ),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(128.dp)
                        .height(154.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            }
        }
    }
}

@Composable
private fun ShowTableRow(item: ModeratorShowItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.show.title,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            style = MaterialTheme.typography.titleSmall,
        )

        Text(
            text = pluralStringResource(R.plurals.moderator_profile_votes, item.summary.count, item.summary.count),
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium,
        )

        Row(
            modifier = Modifier.width(RATING_COLUMN),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = formatRating(item.summary),
                style = MaterialTheme.typography.titleSmall,
            )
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

private const val SUPPORTING_ALPHA = 0.7f

private fun formatRating(summary: RatingSummary): String =
    summary.average?.let {
        String.format(Locale.GERMANY, "%.1f", it)
    } ?: "–"
