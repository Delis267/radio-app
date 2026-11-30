package com.iu.radio_app.ui.moderator.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iu.radio_app.R
import com.iu.radio_app.model.ModerationSummary
import com.iu.radio_app.model.Rating
import com.iu.radio_app.model.RatingSummary
import com.iu.radio_app.model.RatingTarget
import com.iu.radio_app.ui.components.HeroContainer
import com.iu.radio_app.ui.components.HeroTitle
import com.iu.radio_app.ui.theme.RadioappTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

@Composable
fun ModeratorProfileRoute(
    modifier: Modifier = Modifier,
    viewModel: ModeratorProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Läuft bei jedem Öffnen des Tabs, die KI-Zusammenfassung entsteht nur bei neuen Kommentaren
    LaunchedEffect(viewModel) { viewModel.onOpened() }
    ModeratorProfileScreen(
        state = state,
        onToggleOrder = viewModel::onToggleOrder,
        onSummarize = viewModel::onSummarize,
        modifier = modifier,
    )
}

/** Kopf mit Bewertungen bleibt stehen, nur die Kommentare scrollen. */
@Composable
fun ModeratorProfileScreen(
    state: ModeratorProfileUiState,
    onToggleOrder: () -> Unit,
    onSummarize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            !state.loaded -> Unit
            !state.hasRatings -> NoRatings()
            else -> {
                RatingHeader(state)
                CommentsHeader(order = state.order, onToggleOrder = onToggleOrder)
                CommentList(state, onSummarize, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NoRatings() {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(32.dp)) {
        Text(
            stringResource(R.string.moderator_profile_no_ratings),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RatingHeader(state: ModeratorProfileUiState) {
    val summary = state.summary
    HeroContainer {
        HeroTitle(stringResource(R.string.moderator_profile_title), showLine = true)
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                painterResource(R.drawable.ic_star_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.inversePrimary,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                formatAverage(summary),
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            Text(
                pluralStringResource(R.plurals.moderator_profile_votes, summary.count, summary.count),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (stars in 5 downTo 1) {
                StarShareRow(stars = stars, percent = state.percentOf(stars))
            }
        }
    }
}

@Composable
private fun StarShareRow(
    stars: Int,
    percent: Int,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            pluralStringResource(R.plurals.moderator_profile_stars, stars, stars),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.width(82.dp),
        )
        ShareBar(fraction = percent / 100f, modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.moderator_profile_percent, percent),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(56.dp),
        )
    }
}

/** Balken mit runden Enden. Auch ein kleiner Anteil bleibt als Punkt sichtbar. */
@Composable
private fun ShareBar(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.height(BAR_HEIGHT).background(colors.inverseOnSurface.copy(alpha = 0.25f), CircleShape)) {
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .widthIn(min = BAR_HEIGHT)
                    .background(colors.inversePrimary, CircleShape),
            )
        }
    }
}

@Composable
private fun CommentsHeader(
    order: CommentOrder,
    onToggleOrder: () -> Unit,
) {
    val orderLabel =
        stringResource(
            if (order == CommentOrder.NEWEST_FIRST) R.string.moderator_profile_sort_newest else R.string.moderator_profile_sort_oldest,
        )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
    ) {
        Text(stringResource(R.string.moderator_profile_comments), style = MaterialTheme.typography.titleLarge)
        OutlinedButton(
            onClick = onToggleOrder,
            modifier = Modifier.height(38.dp).semantics { stateDescription = orderLabel },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors =
                ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Text(stringResource(R.string.moderator_profile_sort_date))
            Spacer(Modifier.width(8.dp))
            Icon(
                painterResource(R.drawable.ic_sort),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                // Pfeil nach oben für „älteste zuerst“
                modifier = Modifier.size(18.dp).scale(scaleX = 1f, scaleY = if (order == CommentOrder.NEWEST_FIRST) 1f else -1f),
            )
        }
    }
}

@Composable
private fun CommentList(
    state: ModeratorProfileUiState,
    onSummarize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val comments = state.sortedComments
    if (comments.isEmpty()) {
        Text(
            stringResource(R.string.moderator_profile_no_comments),
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        )
        return
    }
    LazyColumn(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp)) {
        if (state.showSummaryCard) {
            item(key = "ai-summary") { SummaryCard(state, onSummarize) }
        }
        itemsIndexed(comments) { index, comment ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CommentRow(comment)
        }
    }
}

/** KI-Zusammenfassung über den Kommentaren. Neu erstellen geht nur, wenn neue Kommentare dazugekommen sind. */
@Composable
private fun SummaryCard(
    state: ModeratorProfileUiState,
    onSummarize: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .padding(top = 8.dp, bottom = 16.dp)
                .fillMaxWidth()
                .background(colors.surfaceContainerLowest, MaterialTheme.shapes.medium)
                .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium)
                .padding(16.dp),
    ) {
        Text(stringResource(R.string.moderator_profile_summary_title), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        // Entsteht automatisch beim Öffnen des Tabs, einen Button gibt es nur nach einem Fehler
        state.aiSummary?.let { Text(it.text, style = MaterialTheme.typography.bodyMedium) }
        when {
            state.summarizing -> {
                if (state.aiSummary != null) Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    SummaryNote(stringResource(R.string.moderator_profile_summary_running))
                }
            }
            state.summaryFailed -> {
                if (state.aiSummary != null) Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.moderator_profile_summary_failed), style = MaterialTheme.typography.bodySmall, color = colors.error)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSummarize,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                ) { Text(stringResource(R.string.snackbar_retry)) }
            }
            // Neue Kommentare bei offenem Tab: erst beim nächsten Öffnen zusammenfassen
            state.canSummarize -> {
                if (state.aiSummary != null) Spacer(Modifier.height(8.dp))
                SummaryNote(stringResource(R.string.moderator_profile_summary_next_open))
            }
        }
    }
}

@Composable
private fun SummaryNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CommentRow(comment: Rating) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    comment.email ?: stringResource(R.string.moderator_profile_comment_unknown_author),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(
                        R.string.moderator_profile_comment_time,
                        formatDate(comment.createdAt),
                        formatTime(comment.createdAt),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CommentStars(comment.stars)
        }
        comment.comment?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CommentStars(stars: Int) {
    val description = stringResource(R.string.moderator_profile_comment_stars, stars)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        for (star in 1..5) {
            Icon(
                painterResource(R.drawable.ic_star_filled),
                contentDescription = null,
                tint = if (star <= stars) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private val BAR_HEIGHT = 14.dp

private fun formatAverage(summary: RatingSummary) = summary.average?.let { String.format(Locale.GERMANY, "%.1f", it) } ?: "–"

// SimpleDateFormat statt java.time, das gibt es erst ab API 26 (minSdk ist 25)
private fun formatDate(instant: Instant) = format("dd.MM.yyyy", instant)

private fun formatTime(instant: Instant) = format("HH:mm", instant)

private fun format(
    pattern: String,
    instant: Instant,
) = SimpleDateFormat(pattern, Locale.GERMANY).format(Date(instant.toEpochMilliseconds()))

private val previewComments =
    listOf(
        Rating(RatingTarget.Moderation("elise"), "lena@radio-app.test", 5, "Deine Geschichten machen den Vormittag besser!", Instant.parse("2026-10-30T10:24:00Z")),
        Rating(RatingTarget.Moderation("elise"), "jonas@radio-app.test", 3, "Spannende Themen! Mir war die Moderation heute etwas zu schnell.", Instant.parse("2026-10-29T10:08:00Z")),
        Rating(RatingTarget.Moderation("elise"), "mia@radio-app.test", 5, "Super Moderation", Instant.parse("2026-10-28T10:24:00Z")),
    )

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ModeratorProfilePreview() {
    RadioappTheme {
        ModeratorProfileScreen(
            state =
                ModeratorProfileUiState(
                    loaded = true,
                    summary = RatingSummary(mapOf(5 to 175, 4 to 7, 3 to 3, 2 to 2, 1 to 1)),
                    comments = previewComments,
                    aiSummary =
                        ModerationSummary(
                            "Die Hörer:innen mögen deine Geschichten, wünschen sich aber ein ruhigeres Tempo.",
                            previewComments.maxOf { it.createdAt },
                        ),
                ),
            onToggleOrder = {},
            onSummarize = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 400)
@Composable
private fun ModeratorProfileNoRatingsPreview() {
    RadioappTheme { ModeratorProfileScreen(state = ModeratorProfileUiState(loaded = true), onToggleOrder = {}, onSummarize = {}) }
}
