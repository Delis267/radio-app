package com.iu.radio_app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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

/**
 * Wie [SortChip], aber mit zwei Tippflächen: [label] wechselt das Kriterium, das Icon die Richtung.
 * Bei [ascending] ist das Icon senkrecht gespiegelt, der Pfeil zeigt nach oben.
 */
@Composable
fun DirectionSortChip(
    label: String,
    ascending: Boolean,
    onClick: () -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val direction = stringResource(if (ascending) R.string.sort_direction_ascending else R.string.sort_direction_descending)
    Row(
        modifier =
            modifier
                .height(36.dp)
                .background(colors.surfaceContainerLowest, shape)
                .border(1.dp, colors.outlineVariant, shape),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxHeight()
                    .clickable(onClickLabel = stringResource(R.string.sort_chip_action), role = Role.Button, onClick = onClick)
                    .padding(horizontal = 12.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
        }
        VerticalDivider(color = colors.outlineVariant)
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxHeight()
                    .width(44.dp)
                    .clickable(
                        onClickLabel = stringResource(R.string.sort_direction_action),
                        role = Role.Button,
                        onClick = onToggleDirection,
                    ),
        ) {
            Icon(
                painterResource(R.drawable.ic_sort),
                contentDescription = direction,
                tint = colors.primary,
                modifier = Modifier.size(14.dp).scale(scaleX = 1f, scaleY = if (ascending) -1f else 1f),
            )
        }
    }
}

@Preview
@Composable
private fun DirectionSortChipPreview() {
    RadioappTheme { DirectionSortChip(label = "Datum", ascending = true, onClick = {}, onToggleDirection = {}) }
}

@Preview
@Composable
private fun SortChipPreview() {
    RadioappTheme { SortChip(label = "Rating", onClick = {}) }
}
