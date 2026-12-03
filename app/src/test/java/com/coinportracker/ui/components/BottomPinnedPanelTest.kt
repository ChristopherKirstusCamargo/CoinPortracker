package com.coinportracker.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 15.0: o saldo do banner fica sempre na base do painel, em qualquer altura escolhida. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BottomPinnedPanelTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun balanceStaysAtBottomForEveryBannerHeight() {
        var heightDp by mutableIntStateOf(160)
        rule.setContent {
            // mesmo contexto da Início: dentro de uma lista (altura sem limite)
            LazyColumn {
                item {
                    BottomPinnedPanel(
                        Modifier.fillMaxWidth().heightIn(min = heightDp.dp).testTag("panel"),
                        top = { Spacer(Modifier.fillMaxWidth().height(56.dp).testTag("top")) },
                        bottom = { Column(Modifier.testTag("balance")) { Spacer(Modifier.fillMaxWidth().height(120.dp)) } },
                    )
                }
                item { Spacer(Modifier.height(800.dp)) }
            }
        }
        for (h in listOf(120, 160, 176, 240, 300, 360, 420)) {
            heightDp = h
            rule.waitForIdle()
            val panel = rule.onNodeWithTag("panel").getUnclippedBoundsInRoot()
            val bal = rule.onNodeWithTag("balance").getUnclippedBoundsInRoot()
            val top = rule.onNodeWithTag("top").getUnclippedBoundsInRoot()
            val expected = maxOf(h.toFloat(), 176f)
            assertEquals("altura do painel em $h dp", expected, (panel.bottom - panel.top).value, 0.6f)
            assertEquals("saldo na base em $h dp", panel.bottom.value, bal.bottom.value, 0.6f)
            assertEquals("barra no topo em $h dp", panel.top.value, top.top.value, 0.6f)
            assertTrue("sem sobreposição em $h dp", bal.top.value >= top.bottom.value - 0.6f)
        }
    }
}
