package com.iu.radio_app.ui.moderator.requests

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.iu.radio_app.R

/** Platzhalter für den Tab der Moderation, bis der Screen nach dem Wireframe `Moderation_04_Wuensche` gebaut ist. */
@Composable
fun ModeratorRequestsRoute(modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        Text(stringResource(R.string.nav_moderator_requests), style = MaterialTheme.typography.titleLarge)
    }
}
