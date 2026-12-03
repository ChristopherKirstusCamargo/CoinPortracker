package com.coinportracker.v15

import com.coinportracker.accounting.*
import com.coinportracker.data.ActivityKind
import com.coinportracker.data.ClassifiedActivity
import com.coinportracker.database.ChainActivityEntity
import com.coinportracker.tax.LotSource
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TreeMap

/** 15.0: importação de extratos e livro contábil (lotes pela blockchain, transferências e custo exato). */
class AccountingTest {
    private val sp = ZoneId.of("America/Sao_Paulo")

    // ---------------- CSV ----------------
    @Test fun binanceSpotNewFormat() {
        val csv = """
            Date(UTC),Pair,Side,Price,Executed,Amount,Fee
            2025-03-10 14:00:00,BTCBRL,BUY,350000,0.01BTC,3500BRL,3.5BRL
            2025-04-02 09:30:00,SOLBRL,SELL,800,2SOL,1600BRL,1.6BRL
        """.trimIndent()
        val r = ExchangeCsv.parse(csv, "Export Trade History.csv")
        assertEquals("Binance", r.format); assertEquals(2, r.trades.size); assertNull(r.error)
        val b = r.trades[0]
        assertEquals("BTC", b.symbol); assertEquals(TradeSide.BUY, b.side); assertEquals("BRL", b.quote)
        assertEquals(0, BigDecimal("0.01").compareTo(b.qtyBd()))
        assertEquals("taxa em BRL entra no custo", 0, BigDecimal("3503.5").compareTo(b.totalBd()))
        assertEquals(LocalDateTime.of(2025, 3, 10, 14, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), b.t)
        val s = r.trades[1]
        assertEquals(TradeSide.SELL, s.side); assertEquals(0, BigDecimal("1598.4").compareTo(s.totalBd()))
    }

    @Test fun binanceSpotOldFormatWithFeeInAsset() {
        val csv = "Date(UTC),Market,Type,Price,Amount,Total,Fee,Fee Coin\n2024-01-05 10:00:00,SOLUSDT,BUY,100,10,1000,0.01,SOL\n"
        val r = ExchangeCsv.parse(csv)
        assertEquals(1, r.trades.size)
        val t = r.trades[0]
        assertEquals("SOL", t.symbol); assertEquals("USDT", t.quote)
        assertEquals("taxa no ativo reduz a quantidade", 0, BigDecimal("9.99").compareTo(t.qtyBd()))
        assertEquals(0, BigDecimal("1000").compareTo(t.totalBd()))
    }

    @Test fun binanceBuyCryptoSkipsFailed() {
        val csv = "Date(UTC),Method,Amount,Price,Fees,Final Amount,Status,Transaction ID\n" +
            "2025-02-01 12:00:00,Card,500 BRL,780 BRL,10 BRL,0.628 SOL,Completed,abc\n" +
            "2025-02-02 12:00:00,Card,500 BRL,780 BRL,10 BRL,0.628 SOL,Failed,def\n"
        val r = ExchangeCsv.parse(csv)
        assertEquals(1, r.trades.size); assertEquals(1, r.skipped)
        assertEquals("SOL", r.trades[0].symbol); assertEquals("BRL", r.trades[0].quote)
        assertEquals(0, BigDecimal("500").compareTo(r.trades[0].totalBd()))
    }

    @Test fun coinbaseWithPreambleLines() {
        val csv = """
            Transactions
            User,someone,abc
            ID,Timestamp,Transaction Type,Asset,Quantity Transacted,Price Currency,Price at Transaction,Subtotal,Total (inclusive of fees and/or spread),Fees and/or Spread,Notes
            1,2025-01-15 13:00:00 UTC,Buy,BTC,0.002,USD,${'$'}95000.00,${'$'}190.00,${'$'}192.99,${'$'}2.99,Bought
            2,2025-01-16 13:00:00 UTC,Send,BTC,0.002,USD,${'$'}95000.00,,,,
            3,2025-02-15 13:00:00 UTC,Advanced Trade Sell,BTC,-0.001,USD,${'$'}98000.00,${'$'}98.00,${'$'}97.50,${'$'}0.50,
        """.trimIndent()
        val r = ExchangeCsv.parse(csv, "coinbase.csv")
        assertEquals("Coinbase", r.format)
        assertEquals(2, r.trades.size); assertEquals(1, r.skipped)
        assertEquals(0, BigDecimal("192.99").compareTo(r.trades[0].totalBd()))
        assertEquals("USD", r.trades[0].quote)
        assertEquals(TradeSide.SELL, r.trades[1].side); assertEquals(0, BigDecimal("0.001").compareTo(r.trades[1].qtyBd()))
        assertEquals(LocalDateTime.of(2025, 1, 15, 13, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), r.trades[0].t)
    }

    @Test fun genericPortugueseSemicolonAndBrazilianDecimals() {
        val csv = "Data;Tipo;Ativo;Quantidade;Preço unitário;Valor total;Taxa\n" +
            "10/03/2025 14:30;Compra;BTC;0,00500000;R$ 350.000,00;R$ 1.750,00;R$ 5,25\n" +
            "11/03/2025 09:00;Venda;SOL;1,5;R$ 800,00;R$ 1.200,00;R$ 3,60\n" +
            "12/03/2025 09:00;Depósito;BRL;1000;;R$ 1.000,00;\n"
        val r = ExchangeCsv.parse(csv, "mercado_bitcoin_extrato.csv")
        assertEquals("Mercado Bitcoin", r.format)
        assertEquals(2, r.trades.size); assertEquals(1, r.skipped)
        val b = r.trades[0]
        assertEquals("BTC", b.symbol); assertEquals(0, BigDecimal("0.005").compareTo(b.qtyBd()))
        assertEquals("BRL", b.quote)
        assertEquals(LocalDateTime.of(2025, 3, 10, 14, 30).atZone(sp).toInstant().toEpochMilli(), b.t)
        assertTrue(b.totalBd() >= BigDecimal("1750"))
        assertEquals(TradeSide.SELL, r.trades[1].side)
    }

    @Test fun unknownColumnsGiveClearError() {
        val r = ExchangeCsv.parse("foo,bar\n1,2\n", "x.csv")
        assertTrue(r.trades.isEmpty()); assertNotNull(r.error)
    }

    @Test fun mergeDeduplicatesSameOperation() {
        val csv = "Date(UTC),Pair,Side,Price,Executed,Amount,Fee\n2025-03-10 14:00:00,BTCBRL,BUY,350000,0.01BTC,3500BRL,0BRL\n"
        val a = ExchangeCsv.parse(csv).trades
        val merged = AccountingRepository.merge(a, ExchangeCsv.parse(csv).trades)
        assertEquals(1, merged.size)
        assertEquals(merged, AccountingRepository.decode(AccountingRepository.encode(merged)))
    }

    // ---------------- Livro ----------------
    private fun row(w: Long, dir: String, sym: String, amt: String, t: Long, hash: String) =
        ChainActivityEntity(w, "SOLANA", hash, t, dir, sym, amt, null, null, null, false, null, null, "coingecko:solana")

    private fun act(kind: ActivityKind, vararg rows: ChainActivityEntity) = ClassifiedActivity(kind, rows.toList(), rows.first(), rows.first().timestamp!!)

    private val day = 86_400_000L
    private val t0 = LocalDateTime.of(2025, 1, 10, 12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun inputs(trades: List<ExchangeTrade> = emptyList()): AccountingInputs {
        val hourly = TreeMap<Long, Double>().apply {
            put(t0 / 3_600_000L * 3600, 200.0)               // SOL a US$ 200 no dia da entrada
            put((t0 + 40 * day) / 3_600_000L * 3600, 150.0)
        }
        val fx = TreeMap<Long, BigDecimal>().apply { put(t0 / day, BigDecimal("6.0")); put((t0 + 40 * day) / day, BigDecimal("5.5")) }
        return AccountingInputs(mapOf("coingecko:solana" to hourly), fx, trades)
    }

    private fun build(c: List<ClassifiedActivity>, inp: AccountingInputs) = AccountingBook.build(c, inp, mapOf(1L to "Phantom", 2L to "Ledger"), BigDecimal("5.0"),
        currentUsd = { _, _ -> 999.0 }, priceKeyOf = { s -> if (s == "SOL") "coingecko:solana" else null })

    @Test fun onChainInflowBecomesEstimatedLotAtHistoricalPrice() {
        val r = build(listOf(act(ActivityKind.IN, row(1, "IN", "SOL", "2", t0, "h1"))), inputs())
        val e = r.events.single()
        assertEquals(LotSource.CHAIN, e.source); assertTrue(e.estimatedPrice)
        assertEquals("preço do dia × câmbio do dia", 0, BigDecimal("1200").compareTo(e.unitBrl!!.setScale(2, java.math.RoundingMode.HALF_EVEN).stripTrailingZeros()))
        assertEquals(0, r.unpriced)
    }

    @Test fun ownWalletMovesAreTransfersNotPurchases() {
        val self = act(ActivityKind.SELF, row(1, "OUT", "SOL", "1", t0, "x"), row(2, "IN", "SOL", "1", t0, "x"))
        val r = build(listOf(self), inputs())
        assertTrue(r.events.isEmpty())
        assertTrue(r.transfers.all { it.label == "Entre carteiras próprias" })
        assertFalse(r.transfers.isEmpty())
    }

    @Test fun exchangeBuyWithdrawnToWalletIsOneExactLotPlusTransfer() {
        val buy = ExchangeTrade(t0 - day, "SOL", TradeSide.BUY, "2", "BRL", "2300", "0", "Binance", "r1")
        val withdraw = act(ActivityKind.IN, row(1, "IN", "SOL", "1.99", t0, "w1")) // taxa de saque
        val r = build(listOf(withdraw), inputs(listOf(buy)))
        val e = r.events.single()
        assertEquals(LotSource.EXCHANGE, e.source); assertFalse(e.estimatedPrice)
        assertEquals(0, BigDecimal("1150").compareTo(e.unitBrl!!.setScale(2, java.math.RoundingMode.HALF_EVEN).stripTrailingZeros()))
        assertEquals("Saque da corretora", r.transfers.single().label)
    }

    @Test fun depositBeforeExchangeSaleIsTransferAndSaleIsExact() {
        val sell = ExchangeTrade(t0 + 41 * day, "SOL", TradeSide.SELL, "1", "BRL", "900", "0", "Binance", "s1")
        val dep = act(ActivityKind.OUT, row(1, "OUT", "SOL", "1", t0 + 40 * day, "d1"))
        val r = build(listOf(dep), inputs(listOf(sell)))
        assertEquals("Envio para a corretora", r.transfers.single().label)
        val e = r.events.single(); assertEquals("OUT", e.kind); assertEquals(LotSource.EXCHANGE, e.source)
    }

    @Test fun usdQuotedTradeUsesFxOfTheDayAndIsMarkedEstimated() {
        val buy = ExchangeTrade(t0, "SOL", TradeSide.BUY, "1", "USDT", "200", "0", "Binance", "u1")
        val e = build(emptyList(), inputs(listOf(buy))).events.single()
        assertEquals(0, BigDecimal("1200").compareTo(e.unitBrl!!.stripTrailingZeros()))
        assertTrue("cotação em dólar: valor em BRL é convertido", e.estimatedPrice)
    }

    @Test fun missingHistoryFallsBackToCurrentPriceAndCountsUnpriced() {
        val far = t0 + 400 * day
        val r = build(listOf(act(ActivityKind.IN, row(1, "IN", "SOL", "1", far, "z"))), inputs())
        assertEquals(1, r.unpriced)
        assertEquals(0, BigDecimal("4995").compareTo(r.events.single().unitBrl!!.stripTrailingZeros()))
    }
}
