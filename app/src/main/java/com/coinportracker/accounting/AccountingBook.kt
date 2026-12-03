package com.coinportracker.accounting

import com.coinportracker.core.Decimals
import com.coinportracker.data.ActivityKind
import com.coinportracker.data.ClassifiedActivity
import com.coinportracker.tax.LotSource
import com.coinportracker.tax.TaxLotEvent
import java.math.BigDecimal
import java.util.NavigableMap
import java.util.TreeMap

/**
 * Dados de apoio do Contábil: preços históricos (USD, por hora, chave DefiLlama), câmbio diário USD→BRL
 * e as compras/vendas importadas de extratos de corretora.
 */
data class AccountingInputs(
    val hourlyUsd: Map<String, NavigableMap<Long, Double>> = emptyMap(),
    val fxDaily: NavigableMap<Long, BigDecimal> = TreeMap(),
    val trades: List<ExchangeTrade> = emptyList(),
)

/** Transferência que não é aquisição nem alienação. */
data class TransferRow(val t: Long, val symbol: String, val qty: BigDecimal, val label: String, val walletName: String?, val hash: String?)

data class LedgerBuild(val events: List<TaxLotEvent>, val transfers: List<TransferRow>, val unpriced: Int)

/**
 * Monta os eventos do livro fiscal:
 * - compras e vendas importadas da corretora entram com o valor exato do extrato;
 * - entradas on-chain que correspondem a uma compra importada (saque da corretora para a carteira) são transferência;
 * - saídas on-chain que antecedem uma venda importada (depósito na corretora) são transferência;
 * - as demais entradas viram lote estimado pelo preço histórico do dia; as demais saídas, alienação estimada;
 * - movimentos entre carteiras próprias e com a conta de stake nunca são compra nem venda.
 */
object AccountingBook {
    private val MC = Decimals.MC
    private const val HOUR = 3_600_000L
    private const val DAY = 86_400_000L
    /** Tolerância para a taxa de saque da corretora (o que chega na carteira é um pouco menor). */
    private val WITHDRAW_TOLERANCE = BigDecimal("0.03")
    /** Janela para casar uma venda importada com o depósito on-chain que a antecede. */
    private const val SELL_WINDOW = 30 * DAY

    fun usdAt(inp: AccountingInputs, key: String?, t: Long): Double? {
        val m = inp.hourlyUsd[key ?: return null] ?: return null
        val h0 = t / HOUR * 3600L
        return m[h0] ?: m.floorEntry(h0)?.takeIf { h0 - it.key <= 36 * 3600 }?.value ?: m.ceilingEntry(h0)?.takeIf { it.key - h0 <= 36 * 3600 }?.value
    }

    fun fxAt(inp: AccountingInputs, t: Long, fallback: BigDecimal?): BigDecimal? {
        val d = t / DAY
        return inp.fxDaily.floorEntry(d)?.takeIf { d - it.key <= 7 }?.value ?: fallback
    }

    /** Valor em BRL de [total] na moeda [quote] no instante [t]. */
    fun toBrl(inp: AccountingInputs, total: BigDecimal, quote: String, t: Long, fxNow: BigDecimal?, priceKeyOf: (String) -> String?): BigDecimal? = when (quote.uppercase()) {
        "BRL" -> total
        "USD", "USDT", "USDC", "BUSD", "FDUSD" -> fxAt(inp, t, fxNow)?.let { total.multiply(it, MC) }
        else -> usdAt(inp, priceKeyOf(quote.uppercase()), t)?.let { u -> fxAt(inp, t, fxNow)?.let { total.multiply(BigDecimal.valueOf(u), MC).multiply(it, MC) } }
    }

    fun build(
        classified: List<ClassifiedActivity>,
        inp: AccountingInputs,
        walletNames: Map<Long, String>,
        fxNow: BigDecimal?,
        currentUsd: (key: String?, symbol: String) -> Double?,
        priceKeyOf: (symbol: String) -> String?,
    ): LedgerBuild {
        val events = ArrayList<TaxLotEvent>()
        val transfers = ArrayList<TransferRow>()
        var unpriced = 0

        // 1) compras e vendas da corretora (valor exato)
        val buys = HashMap<String, MutableList<OpenTrade>>()
        val sells = HashMap<String, MutableList<OpenTrade>>()
        for (tr in inp.trades.sortedBy { it.t }) {
            val sym = tr.symbol.uppercase()
            val key = priceKeyOf(sym) ?: sym
            val brl = toBrl(inp, tr.totalBd(), tr.quote, tr.t, fxNow, priceKeyOf)
            val qty = tr.qtyBd()
            if (qty.signum() <= 0) continue
            val unit = brl?.divide(qty, MC)
            events += TaxLotEvent(tr.t, key, sym, qty, if (tr.side == TradeSide.BUY) "IN" else "OUT", tr.ref, tr.exchange, unit,
                estimatedPrice = brl == null || tr.quote.uppercase() != "BRL", source = LotSource.EXCHANGE)
            (if (tr.side == TradeSide.BUY) buys else sells).getOrPut(sym) { ArrayList() } += OpenTrade(tr, qty)
        }

        // 2) movimentos on-chain
        for (c in classified.sortedBy { it.timestamp }) {
            for (row in c.rows) {
                val qty = row.amount?.toBigDecimalOrNull()?.abs() ?: continue
                if (qty.signum() <= 0) continue
                val sym = row.symbol.ifBlank { "???" }.uppercase()
                val key = row.priceKey ?: priceKeyOf(sym) ?: sym
                val wallet = walletNames[row.walletId]
                when (c.kind) {
                    ActivityKind.SELF -> { transfers += TransferRow(c.timestamp, sym, qty, "Entre carteiras próprias", wallet, row.hash); continue }
                    ActivityKind.OTHER -> continue
                    else -> Unit
                }
                val kind = when (c.kind) {
                    ActivityKind.REWARD -> "REWARD"
                    ActivityKind.IN -> "IN"
                    ActivityKind.OUT -> "OUT"
                    ActivityKind.SWAP -> when (row.direction) { "IN" -> "SWAP_IN"; "OUT" -> "SWAP_OUT"; else -> continue }
                    else -> continue
                }
                if (kind == "IN" && consume(buys[sym], qty, c.timestamp, before = true)) {
                    transfers += TransferRow(c.timestamp, sym, qty, "Saque da corretora", wallet, row.hash); continue
                }
                if (kind == "OUT" && consume(sells[sym], qty, c.timestamp, before = false)) {
                    transfers += TransferRow(c.timestamp, sym, qty, "Envio para a corretora", wallet, row.hash); continue
                }
                val hist = usdAt(inp, key, c.timestamp)
                val usd = hist ?: currentUsd(key, sym)
                val fx = fxAt(inp, c.timestamp, fxNow)
                val unit = if (usd != null && fx != null) BigDecimal.valueOf(usd).multiply(fx, MC) else null
                if (hist == null) unpriced++
                events += TaxLotEvent(c.timestamp, key, row.symbol.ifBlank { sym }, qty, kind, row.hash, wallet, unit, estimatedPrice = true,
                    source = if (kind == "REWARD") LotSource.REWARD else LotSource.CHAIN)
            }
        }
        return LedgerBuild(events, transfers.sortedBy { it.t }, unpriced)
    }

    private class OpenTrade(val trade: ExchangeTrade, var left: BigDecimal)

    /** Abate [qty] das compras (antes de [t]) ou vendas (até 30 dias depois de [t]) ainda não casadas. */
    private fun consume(opens: MutableList<OpenTrade>?, qty: BigDecimal, t: Long, before: Boolean): Boolean {
        if (opens == null) return false
        val eligible = opens.filter { o -> val tt = o.trade.t; o.left.signum() > 0 && if (before) tt <= t + HOUR else tt >= t - HOUR && tt - t <= SELL_WINDOW }
        val avail = eligible.fold(BigDecimal.ZERO) { a, o -> a.add(o.left) }
        val need = qty.multiply(BigDecimal.ONE.subtract(WITHDRAW_TOLERANCE), MC)
        if (avail < need) return false
        var rest = qty
        for (o in eligible) {
            if (rest.signum() <= 0) break
            val take = o.left.min(rest)
            o.left = o.left.subtract(take)
            rest = rest.subtract(take)
        }
        return true
    }
}
