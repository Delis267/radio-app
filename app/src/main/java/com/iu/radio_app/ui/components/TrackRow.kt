package com.iu.radio_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iu.radio_app.R
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.theme.RadioappTheme

/**
 * Songzeile: Cover, Titel und Interpret, rechts optional [trailing] (z. B. Uhrzeit oder Pfeil).
 * Mit [rank] steht links davor die Platznummer, z. B. in einer Rangliste.
 * Abstände nach außen, Klick und Trennlinien legt der Screen über [modifier] und seine Liste fest.
 */
@Composable
fun TrackRow(
    track: Track,
    modifier: Modifier = Modifier,
    artistColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    rank: Int? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (rank != null) {
            // Feste Mindestbreite für bis zu zwei Stellen, damit die Cover untereinander bündig bleiben
            Text(
                stringResource(R.string.track_rank, rank),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.widthIn(min = RANK_MIN_WIDTH),
            )
        }
        CoverImage(track.coverUrl, modifier = Modifier.size(48.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleSmall)
            Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = artistColor)
        }
        trailing()
    }
}

/** Breite der Platznummer „99.“ in `titleLarge`, geschätzt. Ab Platz 100 wird die Spalte breiter. */
private val RANK_MIN_WIDTH = 32.dp

@Preview(showBackground = true)
@Composable
private fun TrackRowPreview() {
    RadioappTheme {
        TrackRow(Track("1", "Erster Titel", "John Doe", null, null, null), modifier = Modifier.padding(20.dp)) {
            Text("11:05 Uhr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TrackRowRankPreview() {
    RadioappTheme {
        Column(modifier = Modifier.padding(20.dp)) {
            TrackRow(Track("1", "Erster Titel", "John Doe", null, null, null), rank = 1)
            TrackRow(Track("2", "Zweiter Titel", "Jane Doe", null, null, null), rank = 333)
        }
    }
}
