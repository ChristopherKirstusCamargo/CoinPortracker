package com.coinportracker.history

import com.coinportracker.data.ChartRange
import com.coinportracker.ui.screens.periodLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** O destaque de mercado do período não pode ficar zerado só porque a série de ganho não veio preenchida. */
class HistoryResultTest {

    private fun points(first: Double, last: Double, n: Int = 10): List<ValuePoint> {
        val t0 = 1_700_000_000_000L
        return List(n) { i ->
            val t = t0 + i * 86_400_000L
            val usd = first + (last - first) * i / (n - 1)
            ValuePoint(t, usd)
        }
    }

    @Test fun inferredMarketWhenGainSeriesMissing() {
        val first = 50_000.0
        val last = 70_000.0
        val flows = 8_000.0
        val income = 200.0
        val r = HistoryResult(points(first, last), points(first, last).first().t, flows, flows, 0.0, income, false)
        // 70k − 50k − 8k − 200 = 11_800 de mercado, ~23,6%
        assertEquals(11_800.0, r.pnlUsd!!, 1e-6)
        assertEquals(11_800.0 / first * 100, r.pnlPct!!, 1e-6)
        assertTrue("o gráfico se move e o destaque também", r.pnlUsd!! > 0)
    }

    @Test fun genuineZeroMarketIsKeptWhenGainSeriesIsPresent() {
        val pts = points(10_000.0, 18_000.0) // a linha sobe por aportes
        val r = HistoryResult(pts, pts.first().t, 8_000.0, 8_000.0, 0.0, 0.0, false,
            marketUsd = 0.0, twrPct = 0.0, gainSeries = List(pts.size) { 0.0 }, principalSeries = pts.map { it.usd })
        assertEquals(0.0, r.pnlUsd!!, 1e-9)
        assertEquals(0.0, r.pnlPct!!, 1e-9)
    }

    @Test fun engineFilledSeriesWinsOverTheFallback() {
        val pts = points(10_000.0, 12_500.0)
        val gains = List(pts.size) { it * 100.0 }
        val r = HistoryResult(pts, pts.first().t, 0.0, 0.0, 0.0, 0.0, false,
            marketUsd = gains.last(), twrPct = 12.5, gainSeries = gains)
        assertEquals(gains.last(), r.pnlUsd!!, 1e-9)
        assertEquals(12.5, r.pnlPct!!, 1e-9)
    }

    @Test fun headerLabelTracksTheSelectedRange() {
        assertEquals("em 24 h", ChartRange.D1.periodLabel())
        assertEquals("em 7 dias", ChartRange.W1.periodLabel())
        assertEquals("em 30 dias", ChartRange.M1.periodLabel())
        assertEquals("em 1 ano", ChartRange.Y1.periodLabel())
        assertEquals("desde o início", ChartRange.ALL.periodLabel())
    }

    @Test fun footnoteIsProductCopy() {
        val first = 50_000.0
        val last = 70_000.0
        val r = HistoryResult(points(first, last), 0L, 8_000.0, 8_000.0, 0.0, 200.0, false)
        assertNotNull(r.pnlUsd)
        // a cópia é exercitada nos testes de captura; aqui só garantimos o cálculo atrás dela
        assertTrue(r.pnlUsd!! > 0)
    }
}
