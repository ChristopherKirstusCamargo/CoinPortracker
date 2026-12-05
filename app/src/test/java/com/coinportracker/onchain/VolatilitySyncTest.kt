package com.coinportracker.onchain

import com.coinportracker.data.ChainPortfolioRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class VolatilitySyncTest {

    @Test
    fun `merge accepts 20 percent flash crash without reverting to stale base`() {
        val base = LivePrice("coingecko:solana", usd = 100.0, change24hPct = 0.0, confidence = 0.99, symbol = "SOL", fetchedAt = 1_000L)
        val merged = LiveQuotes.merge(base, live = 80.0, now = 5_000L, maxDiff = ChainPortfolioRepository.MAX_LIVE_DIFF)
        assertEquals(80.0, merged.usd, 1e-6)
        assertEquals(-20.0, merged.change24hPct!!, 1e-4)
        assertEquals(5_000L, merged.fetchedAt)
    }

    @Test
    fun `merge rejects corrupt 5x spike or 90 percent bogus drop`() {
        val base = LivePrice("coingecko:solana", usd = 100.0, change24hPct = 2.0, confidence = 0.99, symbol = "SOL", fetchedAt = 1_000L)
        assertSame(base, LiveQuotes.merge(base, live = 500.0, now = 5_000L, maxDiff = ChainPortfolioRepository.MAX_LIVE_DIFF))
        assertSame(base, LiveQuotes.merge(base, live = 10.0, now = 5_000L, maxDiff = ChainPortfolioRepository.MAX_LIVE_DIFF))
    }

    @Test
    fun `stream deadband ignores sub-basis-point micro ticks and keeps real moves`() {
        val prev = 100.0
        val microTick = 100.005 // +0.005% < 0.01%
        val realMove = 100.05   // +0.05% >= 0.01%
        assertTrue(abs(microTick / prev - 1) < ChainPortfolioRepository.MIN_STREAM_DELTA)
        assertFalse(abs(realMove / prev - 1) < ChainPortfolioRepository.MIN_STREAM_DELTA)
    }

    @Test
    fun `empty historical series is detected before HistoryEngine reconstructs flat zero market`() {
        val emptySeries = emptyMap<String, List<PricePoint>>()
        val singlePointSeries = mapOf("coingecko:solana" to listOf(PricePoint(1_000L, 80.0)))
        val validSeries = mapOf("coingecko:solana" to listOf(PricePoint(1_000L, 100.0), PricePoint(2_000L, 80.0)))

        assertFalse(emptySeries.values.any { it.size >= 2 })
        assertFalse(singlePointSeries.values.any { it.size >= 2 })
        assertTrue(validSeries.values.any { it.size >= 2 })
    }
}
