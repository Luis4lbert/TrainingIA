package com.fuerza.app

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Recorre la app completa: elegir día, ver un ejercicio, marcar, terminar e historial. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")

    @Test
    fun `flujo completo de un entrenamiento`() {
        rule.waitUntilAtLeastOneExists(hasText("Te toca hoy"), 10_000)
        shot("1-hoy")
        rule.onAllNodesWithText("Empezar").onFirst().performClick()

        rule.waitUntilAtLeastOneExists(hasText("0 de 15 series"), 10_000)
        rule.onNodeWithContentDescription("Completar Sentadilla goblet").performClick()
        rule.waitUntilAtLeastOneExists(hasText("3 de 15 series"), 10_000)
        rule.onNodeWithContentDescription("Completar Sentadilla goblet").assertIsOn()
        rule.waitForIdle()
        Thread.sleep(500) // Los dibujos se leen en segundo plano.
        shot("2-entrenamiento")

        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Peso muerto rumano con mancuernas").performClick()
        rule.mainClock.advanceTimeBy(700)
        Thread.sleep(500)
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithText("Cómo se hace").assertExists()
        shot("3-ejercicio")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true

        rule.waitUntilAtLeastOneExists(hasContentDescription("Completar Sentadilla goblet"), 10_000)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Terminar entrenamiento"))
        rule.onNodeWithText("Terminar entrenamiento").performClick()
        rule.onNodeWithText("Guardar y terminar").performClick()

        rule.waitUntilAtLeastOneExists(hasText("Historial"), 10_000)
        rule.onNodeWithText("Historial").performClick()
        rule.waitUntilAtLeastOneExists(hasText("3 series · 0 min"), 10_000)
        shot("4-historial")
    }
}
