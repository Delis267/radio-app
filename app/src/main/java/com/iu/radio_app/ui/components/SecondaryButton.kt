package com.iu.radio_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iu.radio_app.ui.theme.RadioappTheme

/**
 * Nebenaktion neben oder unter dem [PrimaryButton], z. B. „Meinung ändern“.
 * Gleiche Form und Höhe wie der [PrimaryButton], aber dunkel wie der [HeroContainer] statt orange.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(containerColor = colors.inverseSurface, contentColor = colors.inverseOnSurface),
    ) {
        Text(text)
    }
}

@Preview(showBackground = true)
@Composable
private fun SecondaryButtonPreview() {
    RadioappTheme {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(text = "Meinung ändern", onClick = {}, modifier = Modifier.fillMaxWidth())
            SecondaryButton(text = "Meinung ändern", onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
        }
    }
}
