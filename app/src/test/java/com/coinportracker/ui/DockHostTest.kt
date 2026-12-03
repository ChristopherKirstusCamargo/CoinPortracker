package com.coinportracker.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.coinportracker.settings.ThemeMode
import com.coinportracker.ui.theme.CoinPortrackerTheme
import com.coinportracker.ui.theme.LocalDockInset
import com.coinportracker.ui.theme.LocalHaze
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 14.0: dock flutuante com vidro real sobre o conteúdo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DockHostTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun tabScreensGetDockAndBottomInset() {
        var inset: Dp = (-1).dp
        var hasHaze = false
        rule.setContent {
            CoinPortrackerTheme(ThemeMode.NAVY) {
                val nav = rememberNavController()
                DockHost(nav, "assets") { inset = LocalDockInset.current; hasHaze = LocalHaze.current != null }
            }
        }
        rule.waitForIdle()
        assertTrue("reserva o espaço do dock", inset >= 92.dp)
        assertTrue("conteúdo é fonte do vidro", hasHaze)
        Tab.entries.forEach { rule.onNodeWithContentDescription(it.label).assertIsDisplayed() }
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Tab) and isSelected(), useUnmergedTree = false)
            .assert(androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasContentDescription("Ativos")) or androidx.compose.ui.test.hasContentDescription("Ativos"))
    }

    @Test fun innerScreensHaveNoDockAndNoInset() {
        var inset: Dp = (-1).dp
        rule.setContent {
            CoinPortrackerTheme(ThemeMode.NAVY) {
                val nav = rememberNavController()
                DockHost(nav, null) { inset = LocalDockInset.current }
            }
        }
        rule.waitForIdle()
        assertEquals(0.dp, inset)
        rule.onNodeWithContentDescription("Início").assertDoesNotExist()
    }

    @Test fun dockSwitchesTabs() {
        lateinit var nav: androidx.navigation.NavHostController
        rule.setContent {
            CoinPortrackerTheme(ThemeMode.AMOLED) {
                nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                DockHost(nav, entry?.destination?.route ?: "home") {
                    NavHost(nav, "home") { Tab.entries.forEach { t -> composable(t.route) { androidx.compose.material3.Text("tela ${t.route}") } } }
                }
            }
        }
        rule.onNodeWithText("tela home").assertIsDisplayed()
        rule.onNodeWithContentDescription("Análise").performClick()
        rule.waitForIdle()
        assertEquals("analysis", nav.currentDestination?.route)
        rule.onNodeWithContentDescription("Ajustes").performClick()
        rule.waitForIdle()
        assertEquals("settings", nav.currentDestination?.route)
    }
}
