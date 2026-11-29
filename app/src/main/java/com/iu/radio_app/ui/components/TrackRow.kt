package com.iu.radio_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iu.radio_app.model.Track
import com.iu.radio_app.ui.theme.RadioappTheme

/**
 * Songzeile: Cover, Titel und Interpret, rechts optional [trailing] (z. B. Uhrzeit oder Pfeil).
 * Abstände nach außen, Klick und Trennlinien legt der Screen über [modifier] und seine Liste fest.
 */
@Composable
fun TrackRow(
    track: Track,
    modifier: Modifier = Modifier,
    artistColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        CoverImage(track.coverUrl, modifier = Modifier.size(48.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleSmall)
            Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = artistColor)
        }
        trailing()
    }
}

@Preview(showBackground = true)
@Composable
private fun TrackRowPreview() {
    RadioappTheme {
        TrackRow(Track("1", "Erster Titel", "John Doe", null, null, null), modifier = Modifier.padding(20.dp)) {
            Text("11:05 Uhr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
