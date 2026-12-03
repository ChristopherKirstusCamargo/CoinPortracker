package com.coinportracker.webhost

import com.coinportracker.core.Fmt
import com.coinportracker.data.ActivityClassifier
import com.coinportracker.data.ActivityKind
import com.coinportracker.data.ChartRange
import com.coinportracker.data.HubState
import com.coinportracker.database.ChainActivityEntity
import com.coinportracker.history.HistoryResult
import com.coinportracker.onchain.Network
import com.coinportracker.onchain.PricePoint
import com.coinportracker.settings.WebHostPrefs
import com.coinportracker.ui.ChartData
import com.coinportracker.ui.screens.chartPoints
import com.coinportracker.ui.screens.goalProgress
import com.coinportracker.ui.screens.money
import com.coinportracker.ui.screens.investedMoney
import com.coinportracker.ui.screens.pctOf
import com.coinportracker.ui.screens.price
import com.coinportracker.ui.screens.realPnl
import com.coinportracker.ui.screens.signed
import com.coinportracker.ui.screens.stakingYieldUsd
import com.coinportracker.ui.screens.upOf
import com.coinportracker.ui.screens.walletAddressShort
import java.math.BigDecimal

/**
 * v6.0 — JSON do painel web, montado com as MESMAS funções de formatação e cálculo das telas do app (Resultado real,
 * moeda, ocultar saldos). Com "Ocultar saldos" ligado, todo valor sai mascarado e o gráfico só mostra a forma (0–1).
 * Nenhum endereço completo sai: só o recorte usado no app.
 */
object WebSnapshot {
    private fun s(v: String?) = WebJson.str(v)
    private fun up(b: Boolean?) = when (b) { true -> "\"up\""; false -> "\"down\""; null -> "null" }
    private fun arr(items: List<String>) = items.joinToString(",", "[", "]")

    fun summary(h: HubState, now: Long = System.currentTimeMillis()): String {
        val real = h.realPnl(null)
        val p = h.pnl
        return buildString {
            append("{\"ready\":").append(h.ready).append(",\"hidden\":").append(h.hide).append(",\"currency\":").append(s(h.currency.name))
            append(",\"total\":").append(s(h.money(h.agg.totalUsd)))
            append(",\"change24h\":").append(s(h.signed(h.agg.change24hUsd))).append(",\"change24hPct\":").append(s(pctOf(h.agg.change24hPct))).append(",\"change24hDir\":").append(up(upOf(h.agg.change24hPct)))
            if (real != null) {
                append(",\"invested\":").append(s(h.investedMoney(real.invested))).append(",\"value\":").append(s(h.investedMoney(real.value)))
                append(",\"result\":").append(s(h.investedMoney(real.result, signed = true))).append(",\"resultPct\":").append(s(pctOf(real.resultPct))).append(",\"resultDir\":").append(up(upOf(real.result)))
                if (real.income > 0.005) append(",\"income\":").append(s(h.investedMoney(real.income)))
            }
            append(",\"unrealized\":").append(s(h.signed(p.unrealized))).append(",\"realized\":").append(s(h.signed(p.realized)))
            append(",\"stakingRewards\":").append(s(h.money(h.stakingYieldUsd())))
            append(",\"assets\":").append(h.agg.assets.size).append(",\"wallets\":").append(h.wallets.size).append(",\"unpriced\":").append(h.agg.unpricedCount)
            append(",\"lastSync\":").append(h.wallets.mapNotNull { it.lastSyncAt }.maxOrNull() ?: 0)
            append(",\"errors\":").append(h.wallets.count { it.error != null }).append(",\"now\":").append(now).append('}')
        }
    }

    fun assets(h: HubState): String {
        val total = h.agg.totalUsd.takeIf { it > 0 }
        val rows = h.agg.assets.map { a ->
            val r = h.pnl.assets[a.key]
            buildString {
                append("{\"key\":").append(s(a.key.take(80))).append(",\"symbol\":").append(s(a.symbol.take(16))).append(",\"name\":").append(s(a.name.take(48)))
                append(",\"amount\":").append(s(Fmt.qty(a.amount, h.hide))).append(",\"price\":").append(s(h.price(a.priceUsd)))
                append(",\"value\":").append(s(h.money(a.valueUsd))).append(",\"sort\":").append(if (h.hide) 0.0 else a.valueUsd)
                append(",\"share\":").append(s(total?.let { pctOf(a.valueUsd / it * 100).removePrefix("+") } ?: "—"))
                append(",\"change24h\":").append(s(pctOf(a.change24h))).append(",\"change24hDir\":").append(up(upOf(a.change24h)))
                append(",\"pnl\":").append(s(r?.pnl?.let { h.signed(it) } ?: "—")).append(",\"pnlPct\":").append(s(r?.pnlPct?.let { Fmt.pct(it) } ?: "—")).append(",\"pnlDir\":").append(up(upOf(r?.pnl)))
                append(",\"avgCost\":").append(s(r?.avgCost?.let { h.price(it.toDouble()) } ?: "—"))
                append(",\"cost\":").append(s(r?.cost?.let { h.money(it.toDouble()) } ?: "—"))
                append(",\"networks\":").append(arr(a.networks.map { s(it.label) })).append(",\"staking\":").append(a.staking).append(",\"manual\":").append(a.manual)
                append(WebIcons.field(symbol = a.symbol, key = a.key, priceKey = a.priceKey)).append('}')
            }
        }
        return "{\"hidden\":${h.hide},\"items\":${arr(rows)}}"
    }

    fun allocation(h: HubState): String {
        val total = h.agg.totalUsd.takeIf { it > 0 } ?: 0.0
        val byAsset = h.agg.assets.take(12).map { a -> slice(h, a.symbol, a.valueUsd, if (total > 0) a.valueUsd / total else 0.0, WebIcons.href(a.symbol, a.key, a.priceKey)) } +
            (h.agg.assets.drop(12).sumOf { it.valueUsd }.takeIf { it > 0 }?.let { listOf(slice(h, "Outros", it, if (total > 0) it / total else 0.0, null)) } ?: emptyList())
        val byNet = h.agg.byNetwork.map { slice(h, it.label, it.valueUsd, it.share, WebIcons.href(networkLabel = it.label)) }
        val byWallet = h.agg.byWallet.map { slice(h, it.label, it.valueUsd, it.share, null) }
        return "{\"byAsset\":${arr(byAsset)},\"byNetwork\":${arr(byNet)},\"byWallet\":${arr(byWallet)}}"
    }

    private fun slice(h: HubState, label: String, usd: Double, share: Double, icon: String?) =
        "{\"label\":${s(label.take(48))},\"value\":${s(h.money(usd))},\"share\":${"%.4f".format(java.util.Locale.ROOT, share.coerceIn(0.0, 1.0))},\"icon\":${s(icon)}}"

    fun staking(h: HubState): String {
        val sol = WebIcons.href(symbol = "SOL")
        val items = h.stakes.map { st ->
            "{\"account\":${s(walletAddressShort(st.account))},\"principal\":${s(Fmt.qty(BigDecimal.valueOf(st.principalSol), h.hide) + " SOL")}," +
                "\"rewards\":${s(Fmt.qty(BigDecimal.valueOf(st.rewardsSol), h.hide) + " SOL")},\"rewardsValue\":${s(h.money(st.rewardsUsd))}," +
                "\"apr\":${s(st.aprPct?.let { Fmt.pct(BigDecimal.valueOf(it), signed = false) } ?: "—")},\"complete\":${st.complete},\"epochs\":${st.epochs.size},\"icon\":${s(sol)}}"
        }
        return "{\"total\":${s(h.money(h.stakingYieldUsd()))},\"icon\":${s(sol)},\"items\":${arr(items)}}"
    }

    fun activity(h: HubState, rows: List<ChainActivityEntity>, stakeSigs: Set<String>, q: Map<String, String>): String {
        val limit = q["limit"]?.toIntOrNull()?.coerceIn(1, 100) ?: 50
        val offset = q["offset"]?.toIntOrNull()?.coerceIn(0, 5000) ?: 0
        val kind = q["kind"]?.let { k -> ActivityKind.entries.firstOrNull { it.name == k } }
        val text = q["q"]?.trim()?.lowercase()?.take(40).orEmpty()
        val names = h.wallets.associate { it.id to it.name }
        val all = ActivityClassifier.classify(rows, stakeSigs, keepUndated = true)
            .filter { kind == null || it.kind == kind }
            .filter { c -> text.isEmpty() || c.rows.any { r -> r.symbol.lowercase().contains(text) || (Network.byName(r.network)?.label ?: r.network).lowercase().contains(text) || names[r.walletId]?.lowercase()?.contains(text) == true } }
            .sortedByDescending { it.timestamp }
        val page = all.drop(offset).take(limit).map { c ->
            val r = c.primary
            val amount = r.amount?.toBigDecimalOrNull()
            val sign = when (r.direction) { "IN" -> "+"; "OUT" -> "−"; else -> "" }
            "{\"kind\":${s(c.kind.name)},\"label\":${s(c.kind.label)},\"symbol\":${s(r.symbol.take(16))}," +
                "\"amount\":${s(if (amount == null) "—" else if (h.hide) Fmt.MASK else sign + Fmt.qty(amount.abs()))},\"parts\":${c.rows.size}," +
                "\"network\":${s(Network.byName(r.network)?.label ?: r.network.take(24))},\"wallet\":${s(names[r.walletId]?.take(40) ?: "")}," +
                "\"time\":${c.timestamp},\"failed\":${r.failed}" + WebIcons.field(symbol = r.symbol, networkLabel = Network.byName(r.network)?.label ?: r.network) + "}"
        }
        return "{\"total\":${all.size},\"offset\":$offset,\"items\":${arr(page)}}"
    }

    fun range(q: Map<String, String>): ChartRange = ChartRange.entries.firstOrNull { it.name == q["range"] } ?: ChartRange.M1

    fun chart(h: HubState, range: ChartRange, data: ChartData?): String {
        val pts: List<PricePoint> = h.chartPoints(data).orEmpty()
        if (pts.size < 2) return "{\"range\":${s(range.name)},\"points\":[],\"normalized\":${h.hide}}"
        val vals = pts.map { p -> if (h.hide) p.usd else h.conv(p.usd)?.toDouble() ?: p.usd }
        val (lo, hi) = vals.min() to vals.max()
        val out = pts.indices.map { i ->
            val v = if (h.hide) (if (hi > lo) (vals[i] - lo) / (hi - lo) else 0.5) else vals[i]
            "[${pts[i].t},${"%.6f".format(java.util.Locale.ROOT, v)}]"
        }
        return "{\"range\":${s(range.name)},\"label\":${s(range.label)},\"normalized\":${h.hide},\"currency\":${s(h.currency.name)}," +
            "\"start\":${s(if (h.hide) null else h.money(pts.first().usd))},\"end\":${s(if (h.hide) null else h.money(pts.last().usd))},\"points\":${arr(out)}}"
    }

    fun wallets(h: HubState): String {
        val total = h.agg.totalUsd.takeIf { it > 0 }
        val items = h.wallets.sortedByDescending { it.valueUsd }.map { w ->
            val pnlStr = w.pnlUsd?.let { h.signed(it) } ?: "—"
            val share = total?.let { pctOf(w.valueUsd / it * 100).removePrefix("+") } ?: "—"
            buildString {
                append("{\"id\":").append(w.id).append(",\"name\":").append(s(w.name.take(48)))
                append(",\"address\":").append(s(w.address?.let { walletAddressShort(it) } ?: "Manual"))
                append(",\"kind\":").append(s(w.kind?.label ?: "Manual"))
                append(",\"value\":").append(s(h.money(w.valueUsd))).append(",\"share\":").append(s(share))
                append(",\"pnl\":").append(s(pnlStr)).append(",\"pnlDir\":").append(up(upOf(w.pnlUsd)))
                append(",\"networks\":").append(arr(w.networks.map { s(it.label) }))
                append(",\"icons\":").append(arr(w.networks.map { s(WebIcons.href(networkLabel = it.label)) }))
                append(",\"lastSync\":").append(w.lastSyncAt ?: 0L)
                append(",\"error\":").append(s(w.error?.take(120))).append(",\"watch\":").append(w.watch).append('}')
            }
        }
        return "{\"hidden\":${h.hide},\"total\":${s(h.money(h.agg.totalUsd))},\"items\":${arr(items)}}"
    }

    fun pnl(h: HubState, history: HistoryResult? = null): String {
        val real = h.realPnl(null)
        val p = h.pnl
        val items = h.agg.assets.mapNotNull { a ->
            val r = h.pnl.assets[a.key] ?: return@mapNotNull null
            buildString {
                append("{\"key\":").append(s(a.key.take(80))).append(",\"symbol\":").append(s(a.symbol.take(16))).append(",\"name\":").append(s(a.name.take(48)))
                append(",\"value\":").append(s(h.money(a.valueUsd)))
                append(",\"cost\":").append(s(r.cost?.let { h.money(it.toDouble()) } ?: "—"))
                append(",\"avgCost\":").append(s(r.avgCost?.let { h.price(it.toDouble()) } ?: "—"))
                append(",\"pnl\":").append(s(r.pnl?.let { h.signed(it) } ?: "—")).append(",\"pnlPct\":").append(s(r.pnlPct?.let { Fmt.pct(it) } ?: "—")).append(",\"pnlDir\":").append(up(upOf(r.pnl)))
                append(",\"sort\":").append(if (h.hide) 0.0 else (r.pnl?.abs()?.toDouble() ?: 0.0))
                append(WebIcons.field(symbol = a.symbol, key = a.key, priceKey = a.priceKey)).append('}')
            }
        }
        return buildString {
            append("{\"hidden\":${h.hide},\"currency\":${s(h.currency.name)}")
            if (real != null) {
                append(",\"real\":{\"invested\":").append(s(h.investedMoney(real.invested)))
                append(",\"value\":").append(s(h.investedMoney(real.value)))
                append(",\"result\":").append(s(h.investedMoney(real.result, signed = true)))
                append(",\"resultPct\":").append(s(pctOf(real.resultPct)))
                append(",\"resultDir\":").append(up(upOf(real.result)))
                append(",\"income\":").append(s(h.investedMoney(real.income))).append('}')
            }
            append(",\"total\":").append(s(h.signed(p.total))).append(",\"totalPct\":").append(s(p.totalPct?.let { Fmt.pct(it) } ?: "—")).append(",\"totalDir\":").append(up(upOf(p.total)))
            append(",\"unrealized\":").append(s(h.signed(p.unrealized))).append(",\"realized\":").append(s(h.signed(p.realized)))
            append(",\"income\":").append(s(h.signed(p.income))).append(",\"openCost\":").append(s(h.money(p.openCost)))
            append(",\"staking\":").append(s(h.money(h.stakingYieldUsd())))
            append(",\"items\":").append(arr(items)).append('}')
        }
    }

    fun asset(h: HubState, keyOrSym: String, rows: List<ChainActivityEntity>): String? {
        val a = h.agg.assets.firstOrNull { it.key == keyOrSym }
            ?: h.agg.assets.firstOrNull { it.symbol.equals(keyOrSym, ignoreCase = true) }
            ?: return null
        val r = h.pnl.assets[a.key]
        val total = h.agg.totalUsd.takeIf { it > 0 }
        val names = h.wallets.associate { it.id to it.name }
        val matching = rows.filter { it.symbol.equals(a.symbol, ignoreCase = true) }.sortedByDescending { it.timestamp }.take(20).map { tx ->
            val amt = tx.amount?.toBigDecimalOrNull()
            val sign = when (tx.direction) { "IN" -> "+"; "OUT" -> "−"; else -> "" }
            "{\"direction\":${s(tx.direction)},\"amount\":${s(if (amt == null) "—" else if (h.hide) Fmt.MASK else sign + Fmt.qty(amt.abs()))}," +
                "\"network\":${s(Network.byName(tx.network)?.label ?: tx.network.take(24))},\"wallet\":${s(names[tx.walletId]?.take(40) ?: "")}," +
                "\"time\":${tx.timestamp},\"failed\":${tx.failed}}"
        }
        return buildString {
            append("{\"key\":").append(s(a.key.take(80))).append(",\"symbol\":").append(s(a.symbol.take(16))).append(",\"name\":").append(s(a.name.take(48)))
            append(",\"amount\":").append(s(Fmt.qty(a.amount, h.hide))).append(",\"price\":").append(s(h.price(a.priceUsd)))
            append(",\"value\":").append(s(h.money(a.valueUsd)))
            append(",\"share\":").append(s(total?.let { pctOf(a.valueUsd / it * 100).removePrefix("+") } ?: "—"))
            append(",\"change24h\":").append(s(pctOf(a.change24h))).append(",\"change24hDir\":").append(up(upOf(a.change24h)))
            append(",\"pnl\":").append(s(r?.pnl?.let { h.signed(it) } ?: "—")).append(",\"pnlPct\":").append(s(r?.pnlPct?.let { Fmt.pct(it) } ?: "—")).append(",\"pnlDir\":").append(up(upOf(r?.pnl)))
            append(",\"avgCost\":").append(s(r?.avgCost?.let { h.price(it.toDouble()) } ?: "—"))
            append(",\"cost\":").append(s(r?.cost?.let { h.money(it.toDouble()) } ?: "—"))
            append(",\"networks\":").append(arr(a.networks.map { s(it.label) })).append(",\"staking\":").append(a.staking).append(",\"manual\":").append(a.manual)
            append(WebIcons.field(symbol = a.symbol, key = a.key, priceKey = a.priceKey))
            append(",\"activity\":").append(arr(matching)).append('}')
        }
    }

    fun meta(p: WebHostPrefs, st: WebHostState): String = buildString {
        append("{\"refreshSec\":").append(p.refreshSec)
        append(",\"theme\":").append(s(p.webTheme))
        append(",\"hideValues\":").append(p.webHideValues)
        append(",\"showActivity\":").append(p.showActivity)
        append(",\"showWallets\":").append(p.showWallets)
        append(",\"keepAwake\":").append(p.keepAwake)
        append(",\"port\":").append(st.port)
        append(",\"mdns\":").append(st.mdns)
        append(",\"startedAt\":").append(st.startedAt)
        append(",\"devices\":").append(st.devices.size).append('}')
    }

    /** Meta de patrimônio (15.0). */
    fun goals(h: HubState): String {
        val g = h.goalProgress()
        val st = h.settings
        if (g == null || st.goal == null) return "{\"set\":false}"
        val (target, frac) = g
        val m = { v: BigDecimal -> Fmt.money(v, st.goalCurrency, h.hide) }
        val remaining = (target - target.multiply(BigDecimal.valueOf(frac))).max(BigDecimal.ZERO)
        return "{\"set\":true,\"target\":${s(m(target))},\"progress\":${"%.4f".format(java.util.Locale.ROOT, frac.coerceIn(0.0, 10.0))},\"pct\":${s(pctOf(frac * 100).removePrefix("+"))},\"remaining\":${s(m(remaining))},\"total\":${s(h.money(h.agg.totalUsd))}}"
    }

    /** Resumo do Contábil (15.0): só leitura, valores mascarados com "Ocultar saldos". */
    fun accounting(h: HubState, r: com.coinportracker.tax.TaxReport, now: java.time.LocalDate = java.time.LocalDate.now()): String {
        fun brl(v: BigDecimal?) = s(if (v == null) "—" else if (h.hide) Fmt.MASK else com.coinportracker.tax.TaxEngine.brl(v))
        val latest = r.years.lastOrNull()
        val holdings = latest?.let { r.holdingsByYear[it] }.orEmpty().map { x ->
            "{\"symbol\":${s(x.symbol)},\"qty\":${s(if (h.hide) Fmt.MASK else Fmt.qty(x.qty))},\"cost\":${brl(x.costBrl)},\"estimated\":${x.estimated},\"code\":${s(x.group + "/" + x.code)}" + WebIcons.field(symbol = x.symbol) + "}"
        }
        val purchases = r.lots.filter { it.origin == com.coinportracker.tax.LotOrigin.PURCHASE }
        val sources = com.coinportracker.tax.LotSource.entries.mapNotNull { src ->
            val l = purchases.filter { it.source == src }; if (l.isEmpty()) null
            else "{\"source\":${s(src.label)},\"lots\":${l.size},\"cost\":${brl(l.fold(BigDecimal.ZERO) { a, x -> a + x.costBrl })},\"exact\":${src == com.coinportracker.tax.LotSource.EXCHANGE}}"
        }
        val months = r.months.sortedByDescending { it.month }.take(12).map { m ->
            "{\"month\":${s(m.month.toString())},\"sold\":${brl(m.proceedsBrl)},\"gain\":${brl(m.gainBrl)},\"exempt\":${m.exempt},\"tax\":${brl(m.suggestedTax)}}"
        }
        val y = now.year
        val ym = r.months.filter { it.month.year == y }
        val staking = r.stakingIncome.groupBy { it.date.year }.toSortedMap(compareByDescending { it }).map { (yy, rows) ->
            "{\"year\":$yy,\"total\":${brl(rows.fold(BigDecimal.ZERO) { a, x -> a + (x.valueBrl ?: BigDecimal.ZERO) })},\"count\":${rows.size}}"
        }
        return buildString {
            append("{\"year\":").append(latest ?: y)
            append(",\"lotsCost\":").append(brl(r.purchaseCostBrl)).append(",\"exactCost\":").append(brl(r.exactCostBrl))
            append(",\"invested\":").append(brl(r.investedTotal)).append(",\"imported\":").append(r.importedTrades)
            append(",\"transfers\":").append(r.transfers.size)
            append(",\"soldYear\":").append(brl(ym.fold(BigDecimal.ZERO) { a, m -> a + m.proceedsBrl }))
            append(",\"gainYear\":").append(brl(ym.fold(BigDecimal.ZERO) { a, m -> a + m.gainBrl }))
            append(",\"taxYear\":").append(brl(ym.fold(BigDecimal.ZERO) { a, m -> a + m.suggestedTax }))
            append(",\"exemption\":").append(s(com.coinportracker.tax.TaxEngine.brl(r.rules.exemption())))
            append(",\"holdings\":").append(arr(holdings)).append(",\"sources\":").append(arr(sources))
            append(",\"months\":").append(arr(months)).append(",\"staking\":").append(arr(staking)).append('}')
        }
    }
}
