package com.iu.radio_app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iu.radio_app.R
import com.iu.radio_app.ui.theme.RadioappTheme

/**
 * Zeigt die aktuelle Sortierung als [label]. Antippen wechselt zur nächsten Sortierung, sortiert wird immer absteigend.
 * Welche Sortierungen es gibt, weiß nur der Screen.
 */
@Composable
fun SortChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionLabel = stringResource(R.string.sort_chip_action)
    OutlinedButton(
        onClick = onClick,
        // TalkBack sagt „Doppeltippen zum Sortierung wechseln“ statt nur „Doppeltippen zum Aktivieren“
        modifier =
            modifier.height(36.dp).semantics {
                onClick(label = actionLabel) {
                    onClick()
                    true
                }
            },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(label)
        Spacer(Modifier.width(8.dp))
        Icon(
            painterResource(R.drawable.ic_sort),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Preview
@Composable
private fun SortChipPreview() {
    RadioappTheme { SortChip(label = "Rating", onClick = {}) }
}
