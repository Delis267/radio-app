package com.iu.radio_app.usecase

import android.os.Looper
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.iu.radio_app.MainActivity
import com.iu.radio_app.R
import com.iu.radio_app.data.auth.StubAuthRepository
import com.iu.radio_app.data.radio.SimulatedStation
import dagger.hilt.android.testing.HiltAndroidRule
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/**
 * Grundlage der Use-Case-Tests (ADR 006): startet die ganze App und bedient sie nur über das, was Nutzer:innen sehen.
 * Die Funktionen hier sind die Schritte, aus denen die Szenarien nach „Angenommen, Wenn, Dann“ bestehen.
 * Unterklassen brauchen `@HiltAndroidTest`.
 */
@RunWith(RobolectricTestRunner::class)
abstract class UseCaseTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    protected fun meldeHoererAn() = meldeAn("demo@radio.app", StubAuthRepository.DEMO_PASSWORD)

    protected fun meldeModerationAn() = meldeAn(SimulatedStation.ELISE.email, StubAuthRepository.DEMO_PASSWORD)

    protected fun meldeAn(
        email: String,
        passwort: String,
    ) {
        gibEin(R.string.login_email_label, email)
        gibEin(R.string.login_password_label, passwort)
        tippeAuf(R.string.login_submit)
    }

    protected fun meldeAb() = tippeAuf(R.string.sign_out)

    protected fun oeffneTab(
        @StringRes tab: Int,
    ) {
        val matcher = hasText(text(tab)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        warteAuf(matcher)
        app.onNode(matcher).performClick()
    }

    protected fun tippeAuf(
        @StringRes button: Int,
    ) = tippeAuf(text(button))

    protected fun tippeAuf(button: String) {
        val matcher = hasText(button) and hasClickAction() and isEnabled()
        warteAuf(matcher)
        // Nur in scrollenden Screens nötig, z. B. nicht in der Kopfzeile
        runCatching { app.onNode(matcher).performScrollTo() }
        app.onNode(matcher).performClick()
    }

    protected fun waehleSterne(anzahl: Int) {
        val matcher = hasContentDescription(app.activity.resources.getQuantityString(R.plurals.rating_star, anzahl, anzahl))
        warteAuf(matcher)
        app.onNode(matcher).performScrollTo().performClick()
    }

    /** Füllt das Feld mit der Beschriftung [feld], vorhandener Text wird ersetzt. */
    protected fun gibEin(
        @StringRes feld: Int,
        eingabe: String,
    ) {
        val matcher = hasText(text(feld)) and hasSetTextAction()
        warteAuf(matcher)
        app.onNode(matcher).performTextReplacement(eingabe)
    }

    protected fun sieht(
        @StringRes id: Int,
    ) = sieht(text(id))

    /** Wartet, bis [text] irgendwo auf dem Bildschirm steht, sonst schlägt der Test fehl. */
    protected fun sieht(text: String) = warteAuf(hasText(text))

    /** Wie [sieht] für lange Listen: scrollt, weil diese nur sichtbare Einträge aufbauen. */
    protected fun siehtInListe(text: String) {
        warteAuf(hasScrollToNodeAction())
        app.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    }

    protected fun siehtNicht(
        @StringRes id: Int,
    ) = siehtNicht(text(id))

    protected fun siehtNicht(text: String) = warte("„$text“ ist noch zu sehen") { !istDa(hasText(text)) }

    protected fun text(
        @StringRes id: Int,
    ): String = app.activity.getString(id)

    private fun warteAuf(matcher: SemanticsMatcher) = warte("Nicht gefunden: ${matcher.description}") { istDa(matcher) }

    private fun istDa(matcher: SemanticsMatcher) = app.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    /** Stubs antworten verzögert. Robolectrics Uhr steht still, deshalb stellt jede Prüfung sie ein Stück weiter. */
    private fun warte(
        meldung: String,
        bedingung: () -> Boolean,
    ) = app.waitUntil(meldung, TIMEOUT_MS) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(STEP_MS))
        bedingung()
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
        const val STEP_MS = 50L
    }
}
