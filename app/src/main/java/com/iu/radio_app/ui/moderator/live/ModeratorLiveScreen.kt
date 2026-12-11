package com.iu.radio_app.ui.moderator.live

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.iu.radio_app.R
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Show
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.LiveTag
import com.iu.radio_app.ui.components.OutlinedSection
import com.iu.radio_app.ui.components.TrackRow
import com.iu.radio_app.ui.theme.RadioappTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

/** Verbindet den Live-Bildschirm der Moderator:in mit dem ViewModel. */
@Composable
fun ModeratorLiveRoute(
    modifier: Modifier = Modifier,
    viewModel: ModeratorLiveViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ModeratorLiveScreen(state = state, modifier = modifier)
}

/** Zustandslos: zeigt den Zustand der Moderations-Liveansicht an (Figma `Moderator_01_Live`). */
@Composable
fun ModeratorLiveScreen(
    state: ModeratorLiveUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()),
    ) {
        LiveShowHeader(state.show)

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 30.dp),
        ) {
            RatingsSection(state)

            Spacer(Modifier.height(30.dp))

            TopRequestsSection(state.topRequests)
        }
    }
}

@Composable
private fun LiveShowHeader(show: Show?) {
    HeroContainer {
        if (show == null) {
            LiveTag(text = stringResource(R.string.now_playing_live_tag))
            Spacer(Modifier.height(12.dp))
            HeroTitle(title = stringResource(R.string.moderator_live_no_show), showLine = true)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(end = 16.dp),
                ) {
                    LiveTag(text = stringResource(R.string.now_playing_live_tag))
                    Spacer(Modifier.height(12.dp))
                    HeroTitle(title = show.title, showLine = true)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = formatShowHours(show.startsAt, show.endsAt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }

                AsyncImage(
                    model = show.host.photoUrl,
                    contentDescription = stringResource(R.string.host_photo_description, show.host.name),
                    error = painterResource(R.drawable.placeholder_host_photo),
                    fallback = painterResource(R.drawable.placeholder_host_photo),
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .padding(top = 8.dp)
                            .width(128.dp)
                            .height(145.dp)
                            .clip(RoundedCornerShape(12.dp)),
                )
            }
        }
    }
}

@Composable
private fun RatingsSection(state: ModeratorLiveUiState) {
    Text(
        text = stringResource(R.string.moderator_live_ratings_title),
        style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val showVotes = state.showRatingSummary?.count ?: 0
        RatingCard(
            title = stringResource(R.string.moderator_live_playlist_rating),
            summary = state.showRatingSummary,
            votesCount = showVotes,
            modifier = Modifier.weight(1f),
        )

        val hostVotes = state.hostRatingSummary?.count ?: 0
        RatingCard(
            title = stringResource(R.string.moderator_live_moderation_rating),
            summary = state.hostRatingSummary,
            votesCount = hostVotes,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RatingCard(
    title: String,
    summary: RatingSummary?,
    votesCount: Int,
    modifier: Modifier = Modifier,
) {
    OutlinedSection(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_star_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatRating(summary),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.moderator_live_rating_scale),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = pluralStringResource(R.plurals.moderator_profile_votes, votesCount, votesCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TopRequestsSection(topRequests: List<RequestedTrack>) {
    Text(
        text = stringResource(R.string.moderator_live_top_requests_title),
        style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.height(16.dp))
    if (topRequests.isEmpty()) {
        Text(
            text = stringResource(R.string.moderator_requests_empty),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 12.dp),
        )
    } else {
        topRequests.forEachIndexed { index, requested ->
            key(requested.track.id) {
                if (index > 0) HorizontalDivider()
                TrackRow(
                    track = requested.track,
                    rank = index + 1,
                    modifier = Modifier.padding(vertical = 14.dp),
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = requested.requestCount.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = pluralStringResource(R.plurals.moderator_requests_count, requested.requestCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun formatShowHours(
    startsAt: Instant,
    endsAt: Instant,
): String {
    val start = SimpleDateFormat("H", Locale.GERMANY).format(Date(startsAt.toEpochMilliseconds()))
    val end = SimpleDateFormat("H", Locale.GERMANY).format(Date(endsAt.toEpochMilliseconds()))
    return "$start - $end Uhr"
}

private fun formatRating(summary: RatingSummary?): String = summary?.average?.let { String.format(Locale.GERMANY, "%.1f", it) } ?: "–"

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ModeratorLiveScreenPreview() {
    val sampleShow =
        Show(
            id = "vormittag-mit-elise",
            title = "Vormittag\nmit Elise",
            host = Host("elise", "Elise Müller", "Beschreibung", photoUrl = null, email = "elise@funk.de"),
            startsAt = Instant.parse("2026-11-21T06:00:00Z"),
            endsAt = Instant.parse("2026-11-21T12:00:00Z"),
        )
    val now = Instant.parse("2026-11-21T08:00:00Z")
    val sampleRequests =
        listOf(
            RequestedTrack(Track("1", "Orange", "Marvin Mellow, Robina", null, null, null), requestCount = 189, lastRequestedAt = now),
            RequestedTrack(Track("2", "Ain’t going nowhere without you", "Jamila", null, null, null), requestCount = 57, lastRequestedAt = now),
            RequestedTrack(Track("3", "The Dust", "Licid Bird", null, null, null), requestCount = 54, lastRequestedAt = now),
        )
    RadioappTheme {
        ModeratorLiveScreen(
            state =
                ModeratorLiveUiState(
                    show = sampleShow,
                    showRatingSummary = RatingSummary(mapOf(4 to 20, 5 to 7)),
                    hostRatingSummary = RatingSummary(mapOf(5 to 89)),
                    topRequests = sampleRequests,
                ),
        )
    }
}
