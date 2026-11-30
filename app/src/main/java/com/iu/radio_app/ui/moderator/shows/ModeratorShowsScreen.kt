
package com.iu.radio_app.ui.moderator.shows

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.iu.radio_app.R
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroTitle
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
                    text = "Deine Sendungen",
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
                        text = if (state.sort == ShowSort.RATING)
                            "Rating" else "Stimmen",
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "≡",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Sendung",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Stimmen",
                    modifier = Modifier.width(88.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Rating",
                    modifier = Modifier.width(60.dp),
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            if (state.shows.isEmpty()) {
                Text(
                    text = "Noch keine Sendungen vorhanden",
                    modifier = Modifier.padding(vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                state.sortedShows.forEach { item ->
                    ShowTableRow(item)
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BestShowHeader(state: ModeratorShowsUiState) {
    val best = state.topRated ?: state.sortedShows.firstOrNull()

    HeroContainer {
        Text(
            text = if (state.topRated != null)
                "BELIEBTESTE SENDUNG  •"
            else
                "DEINE SENDUNGEN  •",
            color = MaterialTheme.colorScheme.inversePrimary,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp,
            ),
        )

        Spacer(Modifier.height(18.dp))

        if (best == null) {
            HeroTitle("Noch keine Sendungen")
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatRating(best.summary),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "★",
                            color = MaterialTheme.colorScheme.inversePrimary,
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "· ${best.summary.count} Stimmen",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                AsyncImage(
                    model = best.show.host.photoUrl,
                    contentDescription = "Foto der Moderation",
                    error = painterResource(
                        R.drawable.placeholder_host_photo,
                    ),
                    fallback = painterResource(
                        R.drawable.placeholder_host_photo,
                    ),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(128.dp)
                        .height(155.dp)
                        .clip(RoundedCornerShape(10.dp)),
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
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
        )

        Text(
            text = item.summary.count.toString(),
            modifier = Modifier.width(88.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )

        Row(
            modifier = Modifier.width(60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = formatRating(item.summary),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "★",
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun formatRating(summary: RatingSummary): String =
    summary.average?.let {
        String.format(Locale.GERMANY, "%.1f", it)
    } ?: "–"
