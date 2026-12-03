package com.coinportracker.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.coinportracker.settings.ThemeMode
import com.coinportracker.ui.theme.CoinPortrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 15.0: inspeção dos gráficos — ponto mais próximo e decisão entre arraste do gráfico e rolagem da página. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ChartScrubTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun nearestPointByX() {
        val fx = floatArrayOf(0f, 0.1f, 0.5f, 0.52f, 1f)
        assertEquals(0, ChartScrubMath.nearest(fx, -1f))
        assertEquals(0, ChartScrubMath.nearest(fx, 0.04f))
        assertEquals(1, ChartScrubMath.nearest(fx, 0.06f))
        assertEquals(2, ChartScrubMath.nearest(fx, 0.509f))
        assertEquals(3, ChartScrubMath.nearest(fx, 0.511f))
        assertEquals(4, ChartScrubMath.nearest(fx, 0.9f))
        assertEquals(4, ChartScrubMath.nearest(fx, 7f))
        assertEquals(0, ChartScrubMath.nearest(FloatArray(1), 0.7f))
    }

    @Test fun nearestMatchesLinearScanOnIrregularSeries() {
        val r = java.util.Random(7)
        val fx = FloatArray(500).also { var acc = 0f; for (i in it.indices) { acc += r.nextFloat(); it[i] = acc } }
        val max = fx.last(); for (i in fx.indices) fx[i] /= max
        repeat(2000) {
            val f = r.nextFloat()
            val brute = fx.indices.minBy { kotlin.math.abs(fx[it] - f) }
            assertEquals(kotlin.math.abs(fx[brute] - f), kotlin.math.abs(fx[ChartScrubMath.nearest(fx, f)] - f), 1e-7f)
        }
    }

    @Test fun pixelToIndexHonoursSidePadding() {
        val fx = ChartScrubMath.uniform(11) // 0, 0.1 … 1
        // largura 220 px, margem 10 px → área útil 200 px
        assertEquals(0, ChartScrubMath.index(0f, 220f, 10f, fx))
        assertEquals(0, ChartScrubMath.index(10f, 220f, 10f, fx))
        assertEquals(5, ChartScrubMath.index(110f, 220f, 10f, fx))
        assertEquals(6, ChartScrubMath.index(121f, 220f, 10f, fx))
        assertEquals(10, ChartScrubMath.index(219f, 220f, 10f, fx))
        assertEquals(0f, ChartScrubMath.fraction(5f, 10f, 10f))
    }

    @Test fun gestureDecision() {
        val d = ScrubDecider(hSlop = 3f, vSlop = 8f)
        assertEquals(ScrubPhase.PENDING, d.decide(1f, 1f, 10))
        assertEquals("horizontal curto já inspeciona", ScrubPhase.SCRUB, d.decide(3.2f, 1f, 10))
        assertEquals("vertical rola a página", ScrubPhase.SCROLL, d.decide(1f, 9f, 10))
        assertEquals("vertical lento não vira inspeção", ScrubPhase.PENDING, d.decide(0.5f, 4f, 20))
        assertEquals(ScrubPhase.SCROLL, d.decide(0.5f, 4f, ScrubDecider.HOLD_MS))
        assertEquals("dedo parado inspeciona sem toque longo", ScrubPhase.SCRUB, d.decide(0f, 0f, ScrubDecider.HOLD_MS))
        assertTrue(ScrubDecider.HOLD_MS < 150)
    }

    private fun content(onScrub: (Int?) -> Unit, scroll: androidx.compose.foundation.ScrollState? = null) {
        rule.setContent {
            CoinPortrackerTheme(ThemeMode.NAVY) {
                val s = scroll ?: rememberScrollState()
                Column(Modifier.verticalScroll(s)) {
                    val n = 50
                    val xs = LongArray(n) { it * 60_000L }
                    val ys = FloatArray(n) { (it % 7).toFloat() }
                    Box(Modifier.fillMaxWidth().height(200.dp).testTag("chart")) {
                        LineChart(xs, ys, Color.White, Modifier.fillMaxWidth().height(200.dp), onScrub)
                    }
                    Spacer(Modifier.height(2000.dp))
                }
            }
        }
    }

    @Test fun horizontalDragScrubsToNearestPointsAndClearsOnRelease() {
        val seen = mutableListOf<Int?>()
        content({ seen += it })
        rule.onNodeWithTag("chart").performTouchInput {
            down(Offset(width * 0.1f, height / 2f))
            moveBy(Offset(6f, 0f)) // menos que o touch slop do sistema
            moveTo(Offset(width * 0.5f, height / 2f))
            moveTo(Offset(width - 1f, height / 2f))
        }
        rule.waitForIdle()
        val idx = seen.filterNotNull()
        assertTrue("começa a inspecionar já no primeiro arraste curto: $seen", idx.isNotEmpty())
        assertEquals(49, idx.last())
        assertTrue("passa pelo meio da série", idx.any { it in 22..27 })
        rule.onNodeWithTag("chart").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(null, seen.last())
    }

    @Test fun verticalDragScrollsThePageInsteadOfScrubbing() {
        val seen = mutableListOf<Int?>()
        val scroll = androidx.compose.foundation.ScrollState(0)
        content({ seen += it }, scroll)
        rule.onNodeWithTag("chart").performTouchInput {
            down(Offset(width / 2f, height * 0.8f))
            moveBy(Offset(0f, -10f), delayMillis = 8)
            moveBy(Offset(0f, -60f), delayMillis = 8)
            moveBy(Offset(0f, -60f), delayMillis = 8)
            up()
        }
        rule.waitForIdle()
        assertTrue("sem inspeção: $seen", seen.filterNotNull().isEmpty())
        assertTrue("a página rolou", scroll.value > 0)
    }

    @Test fun holdingStillScrubsWithoutLongPress() {
        val seen = mutableListOf<Int?>()
        content({ seen += it })
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("chart").performTouchInput { down(Offset(width / 2f, height / 2f)) }
        rule.mainClock.advanceTimeBy(ScrubDecider.HOLD_MS + 32)
        rule.waitForIdle()
        assertTrue("mostra o ponto em menos de 150 ms parado: $seen", seen.filterNotNull().isNotEmpty())
        rule.onNodeWithTag("chart").performTouchInput { up() }
        rule.mainClock.autoAdvance = true
    }

    @Test fun donutSliceUnderFinger() {
        val shares = floatArrayOf(0.5f, 0.25f, 0.25f)
        // começa no topo e anda no sentido horário
        assertEquals(0, DonutMath.sliceAt(shares, 40f, -60f, 200f))
        assertEquals(1, DonutMath.sliceAt(shares, -40f, 70f, 200f))
        assertEquals(2, DonutMath.sliceAt(shares, -80f, -10f, 200f))
        assertEquals(-1, DonutMath.sliceAt(shares, 5f, 5f, 200f))
        assertEquals(-2, DonutMath.sliceAt(shares, 150f, 0f, 200f))
    }
}
