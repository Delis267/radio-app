package com.iu.radio_app.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import com.iu.radio_app.R

/**
 * Zeigt [message] einmal als Snackbar im gemeinsamen [snackbarHostState] und meldet danach [onShown].
 * Ohne [onRetry] nur eine kurze Info, mit [onRetry] bekommt sie einen Button mit [actionLabel], Standard „Erneut versuchen“.
 * [onDismissed] läuft, wenn die Snackbar ohne Tippen auf den Button zugeht, z. B. um eine Aktion erst dann auszuführen.
 */
@Composable
fun MessageSnackbar(
    @StringRes message: Int?,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit,
    onRetry: (() -> Unit)? = null,
    @StringRes actionLabel: Int = R.string.snackbar_retry,
    onDismissed: () -> Unit = {},
) {
    val text = message?.let { stringResource(it) }
    val retry = stringResource(actionLabel)
    // Immer die aktuellen Lambdas aufrufen, auch wenn sie sich ändern, während die Snackbar steht
    val currentOnShown by rememberUpdatedState(onShown)
    val currentOnRetry by rememberUpdatedState(onRetry)
    val currentOnDismissed by rememberUpdatedState(onDismissed)
    LaunchedEffect(text) {
        if (text == null) return@LaunchedEffect
        val result =
            if (currentOnRetry == null) {
                snackbarHostState.showSnackbar(text)
            } else {
                // Long statt Indefinite: mit Aktion bliebe sie sonst stehen, bis man „Erneut versuchen“ tippt
                snackbarHostState.showSnackbar(text, actionLabel = retry, duration = SnackbarDuration.Long)
            }
        currentOnShown()
        if (result == SnackbarResult.ActionPerformed) currentOnRetry?.invoke() else currentOnDismissed()
    }
}
