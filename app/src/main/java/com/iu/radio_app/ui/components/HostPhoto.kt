package com.iu.radio_app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.iu.radio_app.R
import com.iu.radio_app.ui.theme.RadioappTheme

/**
 * Foto einer Moderation vom Sender, zugeschnitten auf die Größe aus [modifier].
 * Beim Laden leer, ohne Foto oder bei einem Fehler das Platzhalterbild. Größe und Ecken legt der Screen fest.
 */
@Composable
fun HostPhoto(
    photoUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = photoUrl,
        contentDescription = contentDescription,
        error = painterResource(R.drawable.placeholder_host_photo),
        fallback = painterResource(R.drawable.placeholder_host_photo),
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun HostPhotoPlaceholderPreview() {
    RadioappTheme { HostPhoto(photoUrl = null, contentDescription = "", modifier = Modifier.size(140.dp)) }
}
