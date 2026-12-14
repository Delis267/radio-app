package com.iu.radio_app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iu.radio_app.R
import com.iu.radio_app.model.RequestedTrack
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.theme.RadioappTheme
import kotlin.time.Instant

/** Gewünschter Titel in der Rangliste der Moderation: Platz, Song und rechts die Anzahl der Wünsche. Antippen macht nichts. */
@Composable
fun RequestedTrackRow(
    requested: RequestedTrack,
    rank: Int,
    modifier: Modifier = Modifier,
) {
    TrackRow(requested.track, rank = rank, modifier = modifier.padding(vertical = 14.dp)) {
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

@Preview(showBackground = true)
@Composable
private fun RequestedTrackRowPreview() {
    RadioappTheme {
        RequestedTrackRow(
            RequestedTrack(Track("1", "Orange", "Marvin Mellow, Robina", null, null, null), 189, Instant.parse("2026-11-21T08:00:00Z")),
            rank = 1,
        )
    }
}
