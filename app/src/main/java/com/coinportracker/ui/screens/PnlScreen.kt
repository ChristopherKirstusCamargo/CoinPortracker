package com.coinportracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.coinportracker.core.Fmt
import com.coinportracker.data.ChartRange
import com.coinportracker.data.HubState
import com.coinportracker.domain.Currency
import com.coinportracker.history.HistoryInputs
import com.coinportracker.history.PosKind
import com.coinportracker.portfolio.CostSource
import com.coinportracker.ui.components.*
import com.coinportracker.ui.theme.GlassTier
import com.coinportracker.ui.theme.InsetGlassGroup
import com.coinportracker.ui.theme.LocalExtra
import com.coinportracker.ui.theme.liquidGlass
import com.coinportracker.ui.theme.reveal
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val pnlDayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Fmt.LOCALE)
private val pnlHourFmt = DateTimeFormatter.ofPattern("dd/MM HH:mm", Fmt.LOCALE)

/** Resultado real com o valor pago informado nos Ajustes (null se não informado ou sem câmbio). */
internal fun HubState.stakingYieldUsd(): Double = stakes.sumOf { it.rewardsUsd ?: 0.0 } + stakingIncomeUsd.toDouble()

internal fun HubState.realPnl(series: List<com.coinportracker.onchain.PricePoint>?, principalUsd: List<Double>? = null): com.coinportracker.portfolio.RealPnl? {
    val inv = settings.invested ?: return null
    val f = investedFx() ?: return null
    val yieldCur = stakingYieldUsd() * f
    return com.coinportracker.portfolio.RealPnlCalc.compute(inv.toDouble(), agg.totalUsd, f, series.orEmpty().map { it.t to it.usd }, settings.investedSince, pnl.income.toDouble(), principalUsd, stakingYieldCur = yieldCur)
}

/**
 * v5 — fonte única do Resultado real para Início, Análise e Lucro e prejuízo: usa a série de ganho de mercado do gráfico
 * (quando existe) para Lucro máximo, Devolvido e Maior queda, e o mesmo valor/total pago do topo.
 */
internal fun HubState.realPnlFor(chart: com.coinportracker.ui.ChartData?): com.coinportracker.portfolio.RealPnl? {
    val inv = settings.invested ?: return null
    val f = investedFx() ?: return null
    val pts = chart?.points
    val res = chart?.result
    return com.coinportracker.portfolio.RealPnlCalc.compute(inv.toDouble(), agg.totalUsd, f, pts.orEmpty().map { it.t to it.usd }, settings.investedSince,
        pnl.income.toDouble(), null, stakingYieldCur = stakingYieldUsd() * f, gainUsd = res?.gainSeries?.takeIf { it.size == pts?.size })
}

/**
 * Pontos que o gráfico desenha. Com total pago informado e histórico reconstruído: total pago + lucro em cada instante
 * (mesma linha do Resultado real, descontando o rendimento de staking para que o final da linha coincida com `invested + result`).
 */
internal fun HubState.chartPoints(chart: com.coinportracker.ui.ChartData?): List<com.coinportracker.onchain.PricePoint>? {
    val pts = chart?.points ?: return null
    if (settings.invested == null || investedFx() == null) return pts
    val line = com.coinportracker.portfolio.RealPnlCalc.line(agg.totalUsd, chart.result?.gainSeries, pts.size, yieldUsd = stakingYieldUsd()) ?: return pts
    return List(pts.size) { com.coinportracker.onchain.PricePoint(pts[it].t, line[it]) }
}

/** USD → moeda em que o valor pago foi informado. */
internal fun HubState.investedFx(): Double? = if (settings.investedCurrency == Currency.USD) 1.0 else fx?.toDouble()

/** Valor pago convertido para USD (escala dos gráficos). */
internal fun HubState.investedUsd(): Double? { val inv = settings.invested?.toDouble()?.takeIf { it > 0 } ?: return null; val f = investedFx() ?: return null; return inv / f }

internal fun HubState.investedMoney(v: Double, signed: Boolean = false): String {
    val c = settings.investedCurrency
    val bd = BigDecimal.valueOf(v)
    return if (signed) Fmt.signedMoney(bd, c, hide) else Fmt.money(bd, c, hide)
}

/** Formata um valor em USD da série do gráfico na moeda em que o gráfico foi construído. */
internal fun HubState.chartMoney(usd: Double?, chartCur: Currency?, signed: Boolean = false): String {
    if (usd == null || !usd.isFinite()) return "—"
    val target = chartCur ?: currency
    val converted = when (target) {
        Currency.USD -> BigDecimal.valueOf(usd)
        Currency.BRL -> fx?.let { BigDecimal.valueOf(usd).multiply(it, com.coinportracker.core.Decimals.MC) }
    }
    return if (signed) Fmt.signedMoney(converted, target, hide) else Fmt.money(converted, target, hide)
}

@Composable
fun PnlScreen(vm: com.coinportracker.ui.UiModel, nav: NavHostController) {
    val h by vm.hub.collectAsStateWithLifecycle()
    val chart by vm.chart.collectAsStateWithLifecycle()
    val range by vm.range.collectAsStateWithLifecycle()
    val p = h.pnl
    val x = LocalExtra.current
    val rows = remember(h.pnl, h.agg) {
        h.agg.assets.mapNotNull { a -> p.assets[a.key]?.let { a to it } }.sortedByDescending { (_, r) -> r.pnl?.abs() ?: BigDecimal.valueOf(-1) }
    }
    val cd = chart?.takeIf { it.range == range }
    val pts = remember(h, cd) { h.chartPoints(cd) }
    val real = remember(h, cd) { h.realPnlFor(cd) }
    var scrub by remember(range, pts) { mutableStateOf<Int?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp)) {
        item(key = "top") { V2TopBar("Lucro e prejuízo", { nav.popBackStack() }) }
        item(key = "real") {
            if (real == null) CpCard(Modifier.padding(top = 4.dp), onClick = { nav.navigate("settings/portfolio") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Resultado real", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text("Informe quanto você pagou pelo portfólio para acompanhar lucro, perda e retorno real", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val realDir = upOf(real.result)
                val realTint = when (realDir) { true -> x.gain; false -> x.loss; null -> Color.Unspecified }
                val sp = scrub?.let { pts?.getOrNull(it) }
                val invUsd = h.investedUsd()
                CpCard(Modifier.padding(top = 4.dp), accentTint = realTint) {
                    if (sp != null) {
                        val fmt = if (range == ChartRange.D1 || range == ChartRange.W1) pnlHourFmt else pnlDayFmt
                        val dateText = Instant.ofEpochMilli(sp.t).atZone(ZoneId.systemDefault()).format(fmt)
                        val diffUsd = invUsd?.let { sp.usd - it }
                        val diffPct = invUsd?.takeIf { it > 0 }?.let { (sp.usd - it) / it * 100 }
                        Text(dateText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FitText(h.chartMoney(sp.usd, cd?.currency), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f, fill = false))
                            if (diffUsd != null && diffPct != null) {
                                Spacer(Modifier.width(8.dp))
                                ChangePill(pctOf(diffPct), upOf(diffPct))
                            }
                        }
                        if (diffUsd != null) {
                            Text("P&L no ponto: ${h.chartMoney(diffUsd, cd?.currency, signed = true)}", style = MaterialTheme.typography.labelMedium, color = changeColor(upOf(diffUsd)))
                        }
                    } else {
                        Text("Resultado real", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FitText(h.investedMoney(real.result, signed = true), style = MaterialTheme.typography.headlineSmall, color = changeColor(realDir), modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(8.dp))
                            ChangePill(pctOf(real.resultPct), upOf(real.resultPct))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    pts?.takeIf { it.size >= 2 }?.let { pList ->
                        val xs = remember(pList) { LongArray(pList.size) { pList[it].t } }
                        val ys = remember(pList) { FloatArray(pList.size) { pList[it].usd.toFloat() } }
                        val bs = remember(invUsd, pList) { invUsd?.let { v -> FloatArray(pList.size) { v.toFloat() } } }
                        PnlChart(xs, ys, bs, MaterialTheme.colorScheme.onSurface, x.gain, x.loss, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.fillMaxWidth().height(160.dp)) { scrub = it }
                        Spacer(Modifier.height(12.dp))
                    }
                    val topLabel = when (realDir) { true -> "Lucro"; false -> "Perda"; null -> "Resultado" }
                    val topValue = h.investedMoney(if (realDir == false) -real.lossOnPrincipal else real.result, signed = true)
                    if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) {
                        KeyValue("Investido", h.investedMoney(real.invested))
                        KeyValue("Valor atual", h.investedMoney(real.value))
                        KeyValue(topLabel, topValue, changeColor(realDir))
                        if (real.income > 0.005) KeyValue("Rendimentos de staking", h.investedMoney(real.income, signed = true), changeColor(upOf(real.income)))
                    } else {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BentoStat("Investido", h.investedMoney(real.invested), "do seu bolso", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f).fillMaxHeight())
                            BentoStat("Valor atual", h.investedMoney(real.value), null, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f).fillMaxHeight())
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BentoStat(topLabel, topValue, pctOf(real.resultPct), changeColor(realDir), Modifier.weight(1f).fillMaxHeight())
                            if (real.income > 0.005) {
                                val totalWithYield = real.value - real.invested
                                val totalWithYieldPct = if (real.invested > 0) totalWithYield / real.invested * 100 else 0.0
                                BentoStat("Total c/ staking", h.investedMoney(totalWithYield, signed = true), pctOf(totalWithYieldPct), changeColor(upOf(totalWithYield)), Modifier.weight(1f).fillMaxHeight())
                            } else {
                                val beSub = if (real.breakEvenPct > 0) Fmt.pct(BigDecimal.valueOf(real.breakEvenPct)) else "no positivo"
                                BentoStat("P/ empatar", beSub, if (real.breakEvenPct > 0) "alta necessária" else null, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (real.peakProfit > 0.005) KeyValue("Lucro máximo ${range.periodLabel()}", h.investedMoney(real.peakProfit, signed = true), changeColor(true))
                    if (real.givenBack > 0.005) KeyValue("Devolvido ${range.periodLabel()}", h.investedMoney(-real.givenBack, signed = true), changeColor(false))
                    val f = h.investedFx() ?: 1.0
                    val mkt = cd?.result?.takeIf { range == ChartRange.ALL }?.marketUsd?.times(f)
                    if (mkt != null) {
                        KeyValue("Valorização (preço)", h.investedMoney(mkt, signed = true), changeColor(upOf(mkt)))
                        val other = real.result - mkt
                        if (kotlin.math.abs(other) >= 0.5) KeyValue("Outros (taxas, ajustes)", h.investedMoney(other, signed = true), changeColor(upOf(other)))
                        if (real.income > 0.005) {
                            Hairline(Modifier.padding(vertical = 4.dp))
                            KeyValue("Rendimentos de staking (fora do P&L)", h.investedMoney(real.income, signed = true), changeColor(upOf(real.income)))
                        }
                    } else if (real.income > 0.005) {
                        KeyValue("Valorização", h.investedMoney(real.market, signed = true), changeColor(upOf(real.market)))
                        Hairline(Modifier.padding(vertical = 4.dp))
                        KeyValue("Rendimentos de staking (fora do P&L)", h.investedMoney(real.income, signed = true), changeColor(upOf(real.income)))
                    }
                    if (real.breakEvenPct > 0) KeyValue("Alta para empatar", Fmt.pct(BigDecimal.valueOf(real.breakEvenPct)))
                    real.maxDrawdown?.takeIf { it > 0.0005 }?.let { KeyValue("Maior queda ${range.periodLabel()}", "-" + Fmt.num(it * 100, 1) + "%", changeColor(false)) }
                    Spacer(Modifier.height(12.dp))
                    RangeChips(ChartRange.entries, range, { it.label }, vm::setRange)
                }
            }
        }
        // período
        item(key = "period") {
            val data = chart?.takeIf { it.range == range }
            val res = data?.result
            val pDir = upOf(res?.pnlUsd)
            CpCard(Modifier.padding(top = 12.dp)) {
                Text("Desempenho de mercado ${range.periodLabel()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FitText(if (res != null) h.chartMoney(res.pnlUsd, data.currency, signed = true) else "—", style = MaterialTheme.typography.headlineSmall, color = changeColor(pDir), modifier = Modifier.weight(1f, fill = false))
                    res?.pnlPct?.let { Spacer(Modifier.width(8.dp)); ChangePill(pctOf(it), upOf(it)) }
                }
                if (real == null) { Spacer(Modifier.height(12.dp)); RangeChips(ChartRange.entries, range, { it.label }, vm::setRange) }
                if (res != null) {
                    Spacer(Modifier.height(10.dp))
                    KeyValue("Efeito de preço", h.chartMoney(res.marketUsd, data.currency, signed = true), changeColor(upOf(res.marketUsd)))
                    KeyValue("Rendimentos de staking no período", h.chartMoney(res.incomeUsd, data.currency, signed = true), changeColor(upOf(res.incomeUsd)))
                    KeyValue("Aportes líquidos (fora)", h.chartMoney(res.netFlowsUsd, data.currency, signed = true))
                    KeyValue("Valor no início", h.chartMoney(res.first, data.currency))
                    KeyValue("Valor agora", h.chartMoney(res.last, data.currency))
                    if (res.partial && res.reliableFrom != null) Text("Histórico desde ${Fmt.date(res.reliableFrom)}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                } else if (data != null) Text("Sem histórico suficiente para este período ainda.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
        // total desde o custo (só aparece sem "total pago" informado para não duplicar o card do topo com outra moeda)
        if (real == null) {
            item(key = "total") {
                val hasCost = p.openCost.signum() != 0 || p.realized.signum() != 0 || p.income.signum() != 0
                val estimated = remember(p) { p.assets.values.any { it.source == CostSource.ESTIMATED } }
                val allocated = remember(p) { p.assets.values.any { it.source == CostSource.ALLOCATED } }
                CpCard(Modifier.padding(top = 12.dp).reveal()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Estimativa por ativo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f, fill = false))
                        if (hasCost && allocated) { Spacer(Modifier.width(6.dp)); Tag("Rateio") }
                        else if (hasCost && estimated) { Spacer(Modifier.width(6.dp)); Tag("Estimado") }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (!hasCost) {
                        Text("—", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        KeyValue("Sem preço médio", h.money(p.valueWithoutCost))
                        return@CpCard
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FitText(h.signed(p.total), style = MaterialTheme.typography.headlineSmall, color = changeColor(upOf(p.total)), modifier = Modifier.weight(1f, fill = false))
                        p.totalPct?.let { Spacer(Modifier.width(8.dp)); ChangePill(Fmt.pct(it), upOf(it)) }
                    }
                    val parts = listOf("Não realizado" to p.unrealized, "Realizado" to p.realized, "Rendimentos" to p.income).filter { it.second.signum() != 0 }
                    if (parts.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        val maxAbs = parts.maxOf { it.second.abs() }.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
                        parts.forEach { (l, v) -> BreakdownBar(l, h.signed(v), (v.abs().toDouble() / maxAbs.toDouble()).toFloat(), changeColor(upOf(v))) }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (p.openCost.signum() != 0) KeyValue("Custo das posições abertas", h.money(p.openCost))
                    if (p.missingCost > 0) KeyValue("Sem preço médio", h.money(p.valueWithoutCost))
                }
            }
        }
        // staking e DeFi
        val defi = h.agg.assets.flatMap { a -> a.parts.map { a to it } }.mapNotNull { (a, part) ->
            val k = HistoryInputs.kindOf(part.holding.kind.name, part.holding.symbol, part.holding.name)
            if (k == PosKind.LIQUID_STAKING || k == PosKind.LENDING || k == PosKind.LP) Triple(a, part, k) else null
        }
        if (h.stakes.isNotEmpty() || defi.isNotEmpty()) item(key = "stakeTitle") { SectionTitle("Staking") }
        items(h.stakes, key = { "st:" + it.account }) { s -> StakeCard(h, s) }
        if (defi.isNotEmpty()) item(key = "defi") {
            CpCard(Modifier.padding(top = 8.dp).reveal()) {
                defi.forEachIndexed { idx, (a, part, k) ->
                    if (idx > 0) Hairline(Modifier.padding(vertical = 4.dp))
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TokenIcon(part.holding.iconUrl ?: a.iconUrl, part.holding.symbol, 34.dp, part.holding.network, showBadge = true)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(part.holding.symbol, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(when (k) { PosKind.LIQUID_STAKING -> "Staking líquido"; PosKind.LENDING -> "Empréstimo (lending)"; else -> "Liquidez (LP)" } + " · " + part.holding.network.label,
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        FitText(h.money(part.priceUsd?.let { part.holding.amount.toDouble() * it }), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
        // por ativo
        item(key = "assetsTitle") { SectionTitle("Por ativo") }
        if (rows.isNotEmpty()) {
            item(key = "assetsGroup") {
                InsetGlassGroup(Modifier.reveal()) {
                    rows.forEachIndexed { idx, (a, r) ->
                        if (idx > 0) Hairline(Modifier.padding(horizontal = 10.dp))
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { nav.navigate("asset2/${android.net.Uri.encode(a.key)}") }
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TokenIcon(a.iconUrl, a.symbol, 38.dp, a.networks.firstOrNull(), showBadge = a.networks.isNotEmpty())
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(a.symbol, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    if (a.staking) { Spacer(Modifier.width(6.dp)); Tag("Stake") }
                                }
                                Text(sourceLine(h, r), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 155.dp)) {
                                FitText(if (r.pnl != null) h.signed(r.pnl) else "—", style = MaterialTheme.typography.titleSmall, color = changeColor(upOf(r.pnl)))
                                Text(r.pnlPct?.let { Fmt.pct(it) } ?: "sem custo", style = MaterialTheme.typography.labelMedium, color = if (r.pnl != null) changeColor(upOf(r.pnlPct ?: r.pnl)) else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoStat(label: String, value: String, sub: String?, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .liquidGlass(RoundedCornerShape(16.dp), GlassTier.INNER)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        FitText(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, minScale = 0.8f)
        Spacer(Modifier.height(4.dp))
        FitText(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = color)
        sub?.let {
            Spacer(Modifier.height(2.dp))
            FitText(it, style = MaterialTheme.typography.labelSmall, color = if (color == MaterialTheme.colorScheme.onSurface) MaterialTheme.colorScheme.onSurfaceVariant else color.copy(alpha = 0.85f), minScale = 0.8f)
        }
    }
}

/** "PM R$ 1.234,56 · Estimado · Alta" */
internal fun sourceLine(h: HubState, r: com.coinportracker.portfolio.AssetResult): String {
    val pm = r.avgCost?.let { "PM ${h.price(it)}" }
    val src = when (r.source) {
        CostSource.ESTIMATED -> "Estimado · confiança ${r.estimate?.confidence?.label?.lowercase() ?: "—"}"
        CostSource.USER -> "Informado por você"
        CostSource.LEDGER -> "Suas operações"
        CostSource.NONE -> "Sem histórico de compra"
        CostSource.ALLOCATED -> "Estimado · rateio do total pago"
    }
    val kind = if (r.groupKey.startsWith("staked:")) "Em stake" else null
    return listOfNotNull(kind, pm, src).joinToString(" · ")
}

@Composable
private fun BreakdownBar(label: String, value: String, frac: Float, color: Color) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Row { Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)); Text(value, style = MaterialTheme.typography.bodyMedium, color = color, maxLines = 1) }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(LocalExtra.current.innerCard)) {
            Box(Modifier.fillMaxWidth(frac.coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.72f), color))))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StakeCard(h: HubState, s: com.coinportracker.data.StakeView) {
    val x = LocalExtra.current
    CpCard(Modifier.padding(top = 8.dp).reveal(), accentTint = x.gain) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TokenIcon(com.coinportracker.onchain.Network.SOLANA.iconUrl, "SOL", 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("SOL em stake", style = MaterialTheme.typography.titleSmall)
                Text("Conta ${walletAddressShort(s.account)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            s.aprPct?.let {
                Text(
                    "APR ${Fmt.pct(BigDecimal.valueOf(it), signed = false)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = x.gain,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(x.gain.copy(alpha = 0.14f))
                        .border(0.8.dp, x.gain.copy(alpha = 0.28f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BentoStat("Recompensas", if (h.hide) Fmt.MASK else "+${Fmt.num(s.rewardsSol, 4)} SOL", s.rewardsUsd?.let { h.money(it) }, x.gain, Modifier.weight(1f).fillMaxHeight())
            BentoStat("Delegado", if (h.hide) Fmt.MASK else "${Fmt.num(s.principalSol, 4)} SOL", null, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f).fillMaxHeight())
        }
        s.lastEpochSol?.let {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val st = MaterialTheme.typography.bodySmall; val c = MaterialTheme.colorScheme.onSurfaceVariant
                Text("Última época: " + (if (h.hide) Fmt.MASK else "+${Fmt.num(it, 6)} SOL"), style = st, color = c, maxLines = 1)
                s.activatedAt?.let { a -> Text("· ativo desde ${Fmt.date(a)}", style = st, color = c, maxLines = 1) }
            }
        }
        if (!s.complete) Text("Estimado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}
