package com.iu.radio_app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iu.radio_app.R
import com.iu.radio_app.ui.theme.HeroSupporting
import com.iu.radio_app.ui.theme.RadioappTheme

/** Dunkler Kopfbereich. Definiert nur grobes Layout, Inhalt kommt aus dem jeweiligen Screen */
@Composable
fun HeroContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 32.dp), content = content)
    }
}

/** Große Überschrift im [HeroContainer], optional mit kurzem Strich darunter. */
@Composable
fun HeroTitle(
    title: String,
    modifier: Modifier = Modifier,
    showLine: Boolean = false,
) {
    Column(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        if (showLine) {
            Spacer(Modifier.height(13.dp))
            Box(Modifier.size(width = 32.dp, height = 3.dp).background(MaterialTheme.colorScheme.inversePrimary))
        }
    }
}

/** Nebentext im [HeroContainer], z. B. Album oder Anzahl Stimmen. Gedämpft, damit Titel und Hauptinfo vorgehen. */
@Composable
fun HeroSupportingText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, modifier = modifier, color = HeroSupporting, style = MaterialTheme.typography.bodySmall)
}

/** Beschriftung über dem [HeroTitle] in Großbuchstaben, z. B. „Beliebteste Sendung“. Für etwas, das gerade läuft, [LiveTag]. */
@Composable
fun HeroLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text.uppercase(),
        modifier = modifier,
        color = MaterialTheme.colorScheme.inversePrimary,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp),
    )
}

/** [HeroLabel] mit pulsierendem Punkt, nur für etwas, das gerade läuft. Default ohne [text]: Live */
@Composable
fun LiveTag(
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val color = MaterialTheme.colorScheme.inversePrimary
    val dotAlpha by rememberInfiniteTransition(label = "LiveTag").animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                keyframes {
                    durationMillis = 2520
                    1f at 600 using FastOutSlowInEasing
                    0f at 1560 using FastOutSlowInEasing
                },
            ),
        label = "dotAlpha",
    )
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        HeroLabel(text ?: stringResource(R.string.live_tag_default))
        Spacer(Modifier.width(8.dp))
        // graphicsLayer: Alpha wird nur beim Zeichnen gelesen, die Animation löst keine Recomposition aus
        Box(Modifier.size(6.dp).graphicsLayer { alpha = dotAlpha }.background(color, CircleShape))
    }
}

@Preview
@Composable
private fun HeroWithLinePreview() {
    RadioappTheme {
        HeroContainer {
            LiveTag()
            Spacer(Modifier.height(12.dp))
            HeroTitle("Elise\nMüller", showLine = true)
            Spacer(Modifier.height(14.dp))
            Text("Moderation", style = MaterialTheme.typography.bodyMedium)
            HeroSupportingText("Album: Best of | 2025")
        }
    }
}

@Preview
@Composable
private fun HeroWithoutLinePreview() {
    RadioappTheme {
        HeroContainer { HeroTitle("Dein Songwunsch\nwurde eingereicht") }
    }
}

@Preview
@Composable
private fun LiveTagWithTextPreview() {
    RadioappTheme {
        HeroContainer { LiveTag(text = "Aktuelle Sendung") }
    }
}

@Preview
@Composable
private fun HeroLabelPreview() {
    RadioappTheme {
        HeroContainer { HeroLabel("Beliebteste Sendung") }
    }
}
