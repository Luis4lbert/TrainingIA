package com.fuerza.app

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuerza.app.data.PlanState
import com.fuerza.app.data.assistant.ChatMessage
import com.fuerza.app.data.assistant.PlanDay
import com.fuerza.app.data.assistant.PlanExercise
import com.fuerza.app.domain.TargetUnit
import com.fuerza.app.ui.chat.ChatActions
import com.fuerza.app.ui.chat.ChatScreen
import com.fuerza.app.ui.chat.ChatState
import com.fuerza.app.ui.theme.FuerzaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class ChatScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val names = mapOf("reverse-lunge" to "Zancada hacia atrás", "leg-press" to "Leg press", "plank" to "Plancha frontal")
    private val actions = ChatActions(
        saveKey = { calls += "clave $it" }, forgetKey = {}, send = { calls += "enviar $it" }, retry = {},
        apply = { calls += "aplicar $it" }, reject = {}, clearChat = {}, exerciseName = { names.getValue(it) },
    )

    private fun show(state: ChatState) = rule.setContent { FuerzaTheme { Surface { ChatScreen(state, actions) } } }

    @Test
    fun `sin clave pide una`() {
        show(ChatState(emptyList(), hasKey = false, busy = false, error = null))
        rule.onNodeWithText("Guardar clave").assertIsNotEnabled()
        rule.onNodeWithText("Clave de OpenAI").performTextInput("sk-1")
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/5-clave.png")
        rule.onNodeWithText("Guardar clave").performClick()
        assertEquals(listOf("clave sk-1"), calls)
    }

    @Test
    fun `muestra la propuesta y permite aplicarla`() {
        fun exercise(id: String, sets: Int, min: Int, max: Int, unit: TargetUnit = TargetUnit.REPS, side: Boolean = false) =
            PlanExercise(id, sets, min, max, unit, side, 60, 90, "")
        val plan = listOf(
            PlanDay(
                "Viernes", "Cadena posterior",
                listOf(
                    exercise("reverse-lunge", 2, 8, 8, side = true), exercise("leg-press", 2, 10, 12),
                    exercise("plank", 2, 30, 45, TargetUnit.SECONDS),
                ),
            ),
        )
        show(
            ChatState(
                listOf(
                    ChatMessage(1, true, "Cambia el step-up, me cuesta el equilibrio", null, null),
                    ChatMessage(2, false, "Te propongo cambiarlo por zancada hacia atrás, más estable.", plan, PlanState.PENDING),
                ),
                hasKey = true, busy = false, error = null,
            ),
        )
        rule.onNodeWithText("Zancada hacia atrás, 2 × 8 reps por lado").assertExists()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/6-chat.png")
        rule.onNodeWithText("Usar esta rutina").performClick()
        rule.onNodeWithText("Mensaje").performTextInput("Gracias")
        rule.onNodeWithText("Enviar").performClick()
        assertEquals(listOf("aplicar 2", "enviar Gracias"), calls)
    }
}
