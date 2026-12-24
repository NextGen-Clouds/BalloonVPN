package com.balloonvpn.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.balloonvpn.core.designsystem.component.rememberTyped
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A view model answers late. The field must not lose what was typed meanwhile. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TypingTest {
    @get:Rule val compose = createComposeRule()
    private var kept by mutableStateOf("")
    private val asked = mutableListOf<String>()
    private lateinit var field: Pair<String, (String) -> Unit>

    private fun show() = compose.setContent { field = rememberTyped(kept) { asked += it } }

    private fun type(text: String) {
        compose.runOnIdle { field.second(text) }
        compose.waitForIdle()
    }

    private fun answer(text: String) {
        compose.runOnIdle { kept = text }
        compose.waitForIdle()
    }

    @Test
    fun `late answers change nothing`() {
        show()
        type("0"); type("09"); answer("0")
        assertEquals("09", field.first)
        type("091"); answer("09"); answer("091")
        assertEquals("091", field.first)
        assertEquals(listOf("0", "09", "091"), asked)
    }

    @Test
    fun `a text from elsewhere is shown`() {
        show()
        type("1"); type("12"); answer("12"); answer("")
        assertEquals("", field.first)
    }
}
