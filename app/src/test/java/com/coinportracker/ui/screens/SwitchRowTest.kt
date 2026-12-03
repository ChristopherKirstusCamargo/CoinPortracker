package com.coinportracker.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.coinportracker.settings.ThemeMode
import com.coinportracker.ui.theme.CoinPortrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** O interruptor redesenhado continua sendo um único alvo de toque, com estado anunciado. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SwitchRowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun toggleRoundTrip() {
        var on by mutableStateOf(false)
        rule.setContent { CoinPortrackerTheme(ThemeMode.LIGHT) { SwitchRow("Proteger tela", "Bloqueia capturas", on) { on = it } } }
        rule.onNodeWithText("Proteger tela").assertIsOff().performClick()
        rule.onNodeWithText("Proteger tela").assertIsOn().performClick()
        rule.onNodeWithText("Proteger tela").assertIsOff()
    }
}
