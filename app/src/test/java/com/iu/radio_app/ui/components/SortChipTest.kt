package com.iu.radio_app.ui.components

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.iu.radio_app.ui.theme.RadioappTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SortChipTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `Antippen meldet sich beim Screen und TalkBack nennt die Aktion`() {
        var clicks = 0
        compose.setContent { RadioappTheme { SortChip(label = "Rating", onClick = { clicks++ }) } }

        compose
            .onNodeWithText("Rating")
            .assert(
                SemanticsMatcher("Aktion „Sortierung wechseln“") {
                    it.config.getOrNull(SemanticsActions.OnClick)?.label == "Sortierung wechseln"
                },
            ).performClick()

        assertThat(clicks).isEqualTo(1)
    }

    @Test
    fun `Text und Icon sind getrennte Tippflaechen`() {
        var sortClicks = 0
        var directionClicks = 0
        compose.setContent {
            RadioappTheme {
                DirectionSortChip(label = "Datum", ascending = false, onClick = { sortClicks++ }, onToggleDirection = { directionClicks++ })
            }
        }

        compose.onNodeWithText("Datum").performClick()
        compose.onNodeWithContentDescription("Absteigend sortiert").performClick()

        assertThat(sortClicks).isEqualTo(1)
        assertThat(directionClicks).isEqualTo(1)
    }
}
