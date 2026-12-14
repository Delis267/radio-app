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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.Host
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Show
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroSupportingText
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.components.HostPhoto
import com.iu.radio_app.ui.components.LiveTag
import com.iu.radio_app.ui.components.OutlinedSection
import com.iu.radio_app.ui.components.RequestedTrackRow
import com.iu.radio_app.ui.components.formatAverage
import com.iu.radio_app.ui.components.formatHour
import com.iu.radio_app.ui.theme.RadioappTheme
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

/** Zustandslos: laufende Sendung, eigene Bewertungen und häufigste Songwünsche (Figma `Moderator_01_Live`). */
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
                    HeroSupportingText(
                        stringResource(R.string.moderator_live_show_hours, formatHour(show.startsAt), formatHour(show.endsAt)),
                    )
                }

                HostPhoto(
                    photoUrl = show.host.photoUrl,
                    contentDescription = stringResource(R.string.host_photo_description, show.host.name),
                    modifier =
                        Modifier
                            .padding(top = 8.dp)
                            .size(width = 128.dp, height = 145.dp)
                            .clip(MaterialTheme.shapes.medium),
                )
            }
        }
    }
}

/** Eigene Bewertungen der angemeldeten Person, unabhängig davon, wer gerade moderiert. */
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
        RatingCard(
            title = stringResource(R.string.moderator_live_shows_rating),
            summary = state.showsRatingSummary,
            modifier = Modifier.weight(1f),
        )
        RatingCard(
            title = stringResource(R.string.moderator_live_moderation_rating),
            summary = state.hostRatingSummary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RatingCard(
    title: String,
    summary: RatingSummary,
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
                    text = formatAverage(summary),
                    style = MaterialTheme.typography.headlineLarge,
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
                text = pluralStringResource(R.plurals.rating_votes, summary.count, summary.count),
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
                RequestedTrackRow(requested, rank = index + 1)
            }
        }
    }
}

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
                    showsRatingSummary = RatingSummary(mapOf(4 to 20, 5 to 7)),
                    hostRatingSummary = RatingSummary(mapOf(5 to 89)),
                    topRequests = sampleRequests,
                ),
        )
    }
}
