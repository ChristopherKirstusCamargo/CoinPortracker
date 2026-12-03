package com.coinportracker.portfolio

import com.coinportracker.data.HubState
import com.coinportracker.data.StakeView
import com.coinportracker.domain.Currency
import com.coinportracker.history.CostEstimator
import com.coinportracker.history.Coverage
import com.coinportracker.history.FlowKind
import com.coinportracker.history.HistoryEngine
import com.coinportracker.history.Movement
import com.coinportracker.history.PosId
import com.coinportracker.history.PosKind
import com.coinportracker.history.Position
import com.coinportracker.history.PriceBook
import com.coinportracker.history.ValuePoint
import com.coinportracker.onchain.Aggregator
import com.coinportracker.onchain.HoldingKind
import com.coinportracker.onchain.HoldingSource
import com.coinportracker.onchain.LivePrice
import com.coinportracker.onchain.Network
import com.coinportracker.onchain.TokenHolding
import com.coinportracker.settings.AppSettings
import com.coinportracker.ui.screens.pctOf
import com.coinportracker.ui.screens.upOf
import com.coinportracker.webhost.WebSnapshot
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class PnlAuditFixTest {
    private val day = 86_400_000L

    @Test
    fun realPnlLineEndsAtInvestedPlusResultWhenStakingYieldPresent() {
        // Invested 1000, total value 1020, staking yield 50 -> result = -30 (loss).
        // Chart line must end at 1020 - 50 = 970 (below invested 1000, matching loss).
        val gains = listOf(0.0, 20.0, -30.0)
        val series = listOf(0L to 1000.0, 1L to 1020.0, 2L to 1020.0)
        val real = RealPnlCalc.compute(1000.0, 1020.0, 1.0, series, 0, 0.0, stakingYieldCur = 50.0, gainUsd = gains)!!
        assertEquals(-30.0, real.result, 1e-9)
        assertFalse(real.inProfit)

        val line = RealPnlCalc.line(1020.0, gains, 3, yieldUsd = 50.0)!!
        assertEquals(1000.0 + real.result, line.last(), 1e-9)
        assertTrue(line.last() < 1000.0)
    }

    @Test
    fun allocateComputesPrincipalAvgCostAndProportionalWalletNetworkPnl() {
        val w1 = HoldingSource(1, "Phantom")
        val w2 = HoldingSource(2, "Ledger")
        // 10.5 SOL staked total (10 principal + 0.5 rewards) across 2 wallets: 7 in w1, 3.5 in w2
        val h1 = TokenHolding(Network.SOLANA, "stake:1", "SOL", "SOL em stake", 9, BigDecimal("7"), null, "coingecko:solana", HoldingKind.STAKED, true, coingeckoId = "solana")
        val h2 = TokenHolding(Network.SOLANA, "stake:2", "SOL", "SOL em stake", 9, BigDecimal("3.5"), null, "coingecko:solana", HoldingKind.STAKED, true, coingeckoId = "solana")
        val prices = mapOf("coingecko:solana" to LivePrice("coingecko:solana", 100.0, 0.0, 1.0, "SOL", 0))
        val agg = Aggregator.aggregate(listOf(w1 to h1, w2 to h2), emptyList(), prices, minUsd = 0.0)

        // Invested 1000 USD, staking yield 50 USD (0.5 SOL @ 100). Value = 1050.
        // Expected P&L = 1050 - 1000 - 50 = 0. Principal qty = 10 SOL -> avgCost = 100.00 (matches current price 100.00).
        val res = HoldingsPnlCalc.compute(
            agg.assets, emptyMap(), emptyMap(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            investedUsd = BigDecimal("1000"),
            yieldUsd = mapOf("staked:solana" to BigDecimal("50")),
        )
        val asset = res.assets.getValue("staked:solana")
        assertEquals(0, BigDecimal("100").compareTo(asset.avgCost!!.setScale(4, java.math.RoundingMode.HALF_EVEN)))
        assertEquals(0, BigDecimal.ZERO.compareTo(asset.pnl!!.setScale(4, java.math.RoundingMode.HALF_EVEN)))
        assertEquals(0, BigDecimal("50").compareTo(res.excludedYield.setScale(4, java.math.RoundingMode.HALF_EVEN)))

        val w1Pnl = res.byWallet.getValue("1").pnl
        val w2Pnl = res.byWallet.getValue("2").pnl
        assertEquals(0, BigDecimal.ZERO.compareTo(w1Pnl.add(w2Pnl).setScale(4, java.math.RoundingMode.HALF_EVEN)))
        assertEquals(0, BigDecimal.ZERO.compareTo(res.byNetwork.getValue("SOLANA").pnl.setScale(4, java.math.RoundingMode.HALF_EVEN)))
    }

    @Test
    fun midIntervalDepositCapturesPostDepositPriceChangeWithoutPhantomGain() {
        val sol = PosId(1, "SOLANA", "native")
        val t0 = 0L
        val tMid = 12 * 3_600_000L
        val t1 = 24 * 3_600_000L
        val pos = listOf(Position(sol, "cg:solana", "coingecko:solana", "SOL", 10.0, PosKind.NATIVE, 120.0))
        val moves = listOf(Movement(sol, tMid, 10.0, 0.0, "dep", FlowKind.DEPOSIT))
        val prices = PriceBook(
            mapOf("coingecko:solana" to listOf(ValuePoint(t0, 100.0), ValuePoint(tMid, 100.0), ValuePoint(t1, 120.0))),
            mapOf("coingecko:solana" to 120.0),
            t1,
        )
        val res = HistoryEngine.reconstruct(
            pos, moves, listOf(Coverage(1, "SOLANA", t0, true)), emptyList(),
            prices, t0, t1, points = 2, trimLeadingZeros = false,
        )
        // 0 SOL from t0..tMid (0 gain), then 10 SOL from tMid..t1 as price rises 100 -> 120 (+200 gain)
        assertEquals(200.0, res.marketUsd, 1e-6)
        assertEquals(20.0, res.twrPct!!, 1e-4)
    }

    @Test
    fun formattingGuardsInfinityNaNAndRoundingSign() {
        assertEquals("—", pctOf(Double.POSITIVE_INFINITY))
        assertEquals("—", pctOf(Double.NEGATIVE_INFINITY))
        assertEquals("—", pctOf(Double.NaN))
        assertNull(upOf(Double.POSITIVE_INFINITY))
        assertNull(upOf(Double.NaN))
        // 0.004 rounds to 0.00 -> neutral (null), 0.006 rounds to 0.01 -> true
        assertNull(upOf(0.004))
        assertNull(upOf(-0.004))
        assertEquals(true, upOf(0.006))
        assertEquals(false, upOf(-0.006))
    }

    @Test
    fun webSnapshotStakingAprIsNotMultipliedBy100() {
        val h = HubState(
            ready = true,
            settings = AppSettings(baseCurrency = Currency.BRL),
            fx = BigDecimal("5.0"),
            stakes = listOf(StakeView(1, "7Np41oeYqPefeNQEHSv1UDhYrehxin3NStELsSKCT4K2", 10.0, 0.5, 50.0, 4.5, 0.01, 0L, true)),
        )
        val json = WebSnapshot.staking(h)
        assertTrue("Expected 4,50% in $json", json.contains("\"apr\":\"4,50%\""))
        assertFalse(json.contains("450,00%"))
    }

    @Test
    fun costEstimatorTracksRealizedCostBasisForTotalPct() {
        val sol = PosId(1, "SOLANA", "native")
        val pos = listOf(Position(sol, "cg:solana", "coingecko:solana", "SOL", 5.0, PosKind.NATIVE, 150.0))
        val moves = listOf(
            Movement(sol, 1 * day, 10.0, 0.0, "dep", FlowKind.DEPOSIT),
            Movement(sol, 2 * day, -5.0, 0.0, "swap", FlowKind.TRADE_OUT),
        )
        val est = CostEstimator.estimate(
            pos, moves, emptyList(), listOf(Coverage(1, "SOLANA", 0, true)),
            priceAt = { _, t -> if (t < 2 * day) 100.0 else 120.0 },
            costGroupOf = { it },
            now = 3 * day,
        ).getValue("cg:solana")
        assertEquals(100.0, est.realizedUsd, 1e-6)
        assertEquals(500.0, est.realizedCostUsd, 1e-6)
    }
}
