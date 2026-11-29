package com.iu.radio_app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iu.radio_app.ui.theme.RadioappTheme

/** Weiße Karte mit Rand auf dem hellen Hintergrund, volle Breite. Innenabstand legt [content] selbst fest. */
@Composable
fun OutlinedSection(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
        content = content,
    )
}

@Preview(showBackground = true)
@Composable
private fun OutlinedSectionPreview() {
    RadioappTheme {
        OutlinedSection(modifier = Modifier.padding(20.dp)) {
            Text("Wie gefällt dir dieser Song?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(20.dp))
        }
    }
}
