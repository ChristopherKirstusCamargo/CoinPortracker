package com.coinportracker.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.coinportracker.CoinPortrackerApp
import com.coinportracker.accounting.AccountingRepository
import com.coinportracker.accounting.ExchangeTrade
import com.coinportracker.accounting.TradeSide
import com.coinportracker.core.Fmt
import com.coinportracker.tax.*
import com.coinportracker.ui.MainViewModel
import com.coinportracker.ui.components.*
import com.coinportracker.ui.theme.liquidGlass
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Seções do Contábil (15.0). */
enum class AcctTab(val label: String) { RESUMO("Resumo"), LOTES("Aquisições"), VENDAS("Vendas"), RENDIMENTOS("Rendimentos"), DECLARACAO("Declaração"), EXPORTAR("Exportar") }

@Composable
fun AccountingScreen(vm: com.coinportracker.ui.UiModel, nav: NavHostController, initialTab: AcctTab = AcctTab.RESUMO) {
    val h by vm.hub.collectAsStateWithLifecycle()
    val activity by vm.allActivity.collectAsStateWithLifecycle()
    val stakeSigs by vm.stakeSignatures.collectAsStateWithLifecycle()
    val inputs by vm.accounting.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val taxRepo = remember { (ctx.applicationContext as? CoinPortrackerApp)?.container?.tax ?: TaxRulesRepository(ctx) }
    val rules by taxRepo.rules.collectAsState(TaxRules.default())
    // informe montado fora da thread principal; enquanto recalcula, a tela mostra o anterior
    val reportState by produceState<TaxReport?>(null, h, activity, rules, stakeSigs, inputs) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            TaxFromPortfolio.report(h, activity, stakeSigs, rules, inputs = inputs)
        }
    }
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var year by rememberSaveable { mutableIntStateOf(0) }
    val full = vm as? MainViewModel
    var pending by remember { mutableStateOf<Pair<String, suspend () -> ByteArray>?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        val p = pending; pending = null
        if (uri != null && p != null) full?.writeBytes(uri, p.second, p.first)
    }
    fun export(name: String, ok: String, bytes: suspend () -> ByteArray) { pending = ok to bytes; save.launch(name) }
    var importMsg by remember { mutableStateOf<String?>(null) }
    val openCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) vm.importExchangeCsv(uri) { r -> importMsg = importText(r) }
    }
    var confirmClear by remember { mutableStateOf(false) }

    val report = reportState
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
        item(key = "top") { V2TopBar("Contábil", if (nav.previousBackStackEntry != null) ({ nav.popBackStack() }) else null) }
        item(key = "tabs") {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                items(AcctTab.entries, key = { it.name }) { t -> SortChip(t.label, t == tab) { tab = t } }
            }
        }
        if (report == null) {
            item(key = "load") {
                ShimmerBlock(Modifier.fillMaxWidth().height(120.dp), 20.dp)
                Spacer(Modifier.height(12.dp))
                ShimmerBlock(Modifier.fillMaxWidth().height(180.dp), 20.dp)
            }
            return@LazyColumn
        }
        val years = report.years
        val selYear = year.takeIf { it in years } ?: years.lastOrNull() ?: LocalDate.now().year
        when (tab) {
            AcctTab.RESUMO -> resumo(report, h.settings.invested != null, inputs.trades.size) { tab = it }
            AcctTab.LOTES -> lotes(report)
            AcctTab.VENDAS -> vendas(report)
            AcctTab.RENDIMENTOS -> rendimentos(report)
            AcctTab.DECLARACAO -> declaracao(report, years, selYear) { year = it }
            AcctTab.EXPORTAR -> exportar(report, selYear, inputs.trades, full != null, importMsg,
                onCsv = { export("coinportracker-informe-$selYear.csv", "CSV do informe salvo.") { TaxCsv.build(report).toByteArray(Charsets.UTF_8) } },
                onPdf = { export("coinportracker-informe-$selYear.pdf", "PDF do informe salvo.") { TaxPdf.build(report) } },
                onImport = { openCsv.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")) },
                onClear = { confirmClear = true })
        }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Remover extratos importados?") },
        text = { Text("Os lotes voltam a ser estimados pela blockchain.") },
        confirmButton = { TextButton(onClick = { confirmClear = false; vm.clearExchangeImports(); importMsg = null }) { Text("Remover") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } })
}

internal fun importText(r: AccountingRepository.ImportResult): String = when {
    r.error != null -> r.error
    r.added == 0 && r.duplicates > 0 -> "${r.format}: nenhuma operação nova (${r.duplicates} já importadas)."
    else -> "${r.format}: ${r.added} operações importadas" + (if (r.duplicates > 0) " · ${r.duplicates} repetidas" else "") + (if (r.skipped > 0) " · ${r.skipped} linhas ignoradas" else "") + "."
}

private fun dateOf(t: Long) = Fmt.date(t)
private fun dateOf(d: LocalDate) = Fmt.date(d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())

@Composable
private fun StatRow(label: String, value: String, sub: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            sub?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        FitText(value, style = MaterialTheme.typography.titleSmall, modifier = Modifier.widthIn(max = 180.dp))
    }
}

@Composable
private fun SourceBadge(source: LotSource, estimated: Boolean) {
    val text = if (estimated && source == LotSource.CHAIN) "Blockchain · estimado" else if (estimated && source != LotSource.EXCHANGE) "${source.label} · estimado" else source.label
    Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier.liquidGlassBadge().padding(horizontal = 8.dp, vertical = 3.dp))
}

@Composable
private fun Modifier.liquidGlassBadge(): Modifier = this.liquidGlass(RoundedCornerShape(50), com.coinportracker.ui.theme.GlassTier.PILL)

private fun LazyListScope.resumo(r: TaxReport, hasInvested: Boolean, imported: Int, go: (AcctTab) -> Unit) {
    val purchases = r.lots.filter { it.origin == LotOrigin.PURCHASE }
    val bySource = purchases.groupBy { it.source }
    val latestYear = r.years.lastOrNull()
    val holdings = latestYear?.let { r.holdingsByYear[it] }.orEmpty()
    item(key = "r:pos") {
        CpCard {
            Text("Posição pelo custo médio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            FitText(TaxEngine.brl(holdings.fold(BigDecimal.ZERO) { a, x -> a + x.costBrl }), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            if (holdings.isEmpty()) Text("Sem posição com custo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            holdings.forEach { StatRow(it.symbol, TaxEngine.brl(it.costBrl), Fmt.qty(it.qty) + (if (it.estimated) " · estimado" else "")) }
        }
    }
    item(key = "r:src") {
        CpCard(Modifier.padding(top = 12.dp), onClick = { go(AcctTab.LOTES) }) {
            Text("Origem do custo", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            for (s in LotSource.entries) {
                val l = bySource[s].orEmpty(); if (l.isEmpty()) continue
                StatRow(s.label, TaxEngine.brl(l.fold(BigDecimal.ZERO) { a, x -> a + x.costBrl }), "${l.size} lote" + (if (l.size == 1) "" else "s") + if (s == LotSource.EXCHANGE) " · exato" else " · estimado")
            }
            if (purchases.isEmpty()) Text("Nenhuma compra encontrada.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (imported == 0) Text("Importe o extrato da corretora em Exportar para custo exato.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
    item(key = "r:rec") {
        CpCard(Modifier.padding(top = 12.dp)) {
            Text("Conciliação", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            StatRow("Custo das compras (lotes)", TaxEngine.brl(r.purchaseCostBrl))
            StatRow("Valor investido informado", r.investedTotal?.let { TaxEngine.brl(it) } ?: "—")
            r.investedTotal?.let { inv -> StatRow("Diferença", TaxEngine.brl(r.purchaseCostBrl - inv)) }
            Text(
                if (hasInvested) "Lotes estimados foram ajustados para somar o valor investido; lotes de extrato ficam exatos. O resultado no restante do app continua pelo valor investido."
                else "Sem valor investido informado, os lotes usam o preço do dia de cada entrada.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
    item(key = "r:year") {
        val y = LocalDate.now().year
        val months = r.months.filter { it.month.year == y }
        CpCard(Modifier.padding(top = 12.dp), onClick = { go(AcctTab.VENDAS) }) {
            Text("$y", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            StatRow("Vendas", TaxEngine.brl(months.fold(BigDecimal.ZERO) { a, m -> a + m.proceedsBrl }))
            StatRow("Ganho", TaxEngine.brl(months.fold(BigDecimal.ZERO) { a, m -> a + m.gainBrl }))
            StatRow("Imposto sugerido", TaxEngine.brl(months.fold(BigDecimal.ZERO) { a, m -> a + m.suggestedTax }), months.count { !it.exempt }.let { if (it == 0) "Todos os meses isentos" else "$it ${if (it == 1) "mês" else "meses"} acima de ${TaxEngine.brl(r.rules.exemption())}" })
            StatRow("Staking", TaxEngine.brl(r.stakingIncome.filter { it.date.year == y }.fold(BigDecimal.ZERO) { a, s -> a + (s.valueBrl ?: BigDecimal.ZERO) }))
            StatRow("Transferências", r.transfers.size.toString(), "Entre carteiras e corretora · não tributadas")
        }
    }
}

private fun LazyListScope.lotes(r: TaxReport) {
    val lots = r.lots.filter { it.origin == LotOrigin.PURCHASE }.sortedByDescending { it.acquiredOn }
    item(key = "l:t") { SectionTitle("Lotes de compra") }
    if (lots.isEmpty()) item(key = "l:e") { EmptyLine("Nenhuma compra encontrada.") }
    items(lots, key = { "l:${it.hash}:${it.symbol}:${it.acquiredOn}:${it.qty}:${it.source}" }) { l ->
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l.symbol, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.width(8.dp))
                    SourceBadge(l.source, l.estimated)
                }
                Text(listOfNotNull(dateOf(l.acquiredOn), l.walletName).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 170.dp)) {
                FitText(Fmt.qty(l.qty), style = MaterialTheme.typography.titleSmall)
                FitText(TaxEngine.brl(l.costBrl), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (l.qty.signum() > 0) FitText("${TaxEngine.brl(l.costBrl.divide(l.qty, 2, java.math.RoundingMode.HALF_EVEN))}/un", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    item(key = "tr:t") { SectionTitle("Transferências") }
    if (r.transfers.isEmpty()) item(key = "tr:e") { EmptyLine("Nenhuma transferência reconhecida.") }
    items(r.transfers.sortedByDescending { it.t }, key = { "tr:${it.hash}:${it.t}:${it.symbol}:${it.qty}" }) { t ->
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${t.symbol} · ${t.label}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(dateOf(t.t), t.walletName).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            FitText(Fmt.qty(t.qty), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.widthIn(max = 150.dp))
        }
    }
}

private fun LazyListScope.vendas(r: TaxReport) {
    item(key = "v:t") { SectionTitle("Vendas por mês") }
    item(key = "v:n") { Text("Isenção para vendas de até ${TaxEngine.brl(r.rules.exemption())} no mês (soma de todos os criptoativos).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp)) }
    if (r.months.isEmpty()) item(key = "v:e") { EmptyLine("Nenhuma venda no histórico.") }
    items(r.months.sortedByDescending { it.month }, key = { "m:${it.month}" }) { m ->
        CpCard(Modifier.padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.month.format(java.time.format.DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Fmt.LOCALE)).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                ChangePill(if (m.exempt) "Isento" else "Tributável", if (m.exempt) null else false)
            }
            Spacer(Modifier.height(8.dp))
            KeyValue("Total vendido", TaxEngine.brl(m.proceedsBrl))
            KeyValue("Custo médio", TaxEngine.brl(m.costBrl))
            KeyValue("Ganho", TaxEngine.brl(m.gainBrl), changeColor(upOf(m.gainBrl)))
            if (!m.exempt) {
                KeyValue("Ganho tributável", TaxEngine.brl(m.taxableGain))
                KeyValue("DARF ${r.rules.darfCode}", TaxEngine.brl(m.suggestedTax))
                Text(r.rules.darfDue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            m.disposals.forEach { d ->
                Text("${d.date?.let { dateOf(it) } ?: d.month} · ${d.symbol} ${Fmt.qty(d.qty)} · ${d.source.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            if (m.estimated) Text("Valores estimados", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

private fun LazyListScope.rendimentos(r: TaxReport) {
    item(key = "s:t") { SectionTitle("Rendimentos de staking") }
    item(key = "s:sum") {
        val byYear = r.stakingIncome.groupBy { it.date.year }.toSortedMap(compareByDescending { it })
        if (byYear.isNotEmpty()) CpCard(Modifier.padding(bottom = 10.dp)) {
            byYear.forEach { (y, rows) -> StatRow("$y", TaxEngine.brl(rows.fold(BigDecimal.ZERO) { a, s -> a + (s.valueBrl ?: BigDecimal.ZERO) }), "${rows.size} recebimentos") }
        }
    }
    if (r.stakingIncome.isEmpty()) item(key = "s:e") { EmptyLine("Nenhum rendimento de staking identificado.") }
    items(r.stakingIncome.sortedByDescending { it.date }, key = { "s:${it.hash}:${it.date}:${it.qty}" }) { s ->
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${s.symbol} · ${dateOf(s.date)}", style = MaterialTheme.typography.bodyMedium)
                if (s.estimated) Text("estimado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 170.dp)) {
                FitText(Fmt.qty(s.qty), style = MaterialTheme.typography.bodyMedium)
                s.valueBrl?.let { FitText(TaxEngine.brl(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

private fun LazyListScope.declaracao(r: TaxReport, years: List<Int>, selYear: Int, onYear: (Int) -> Unit) {
    val holdings = r.holdingsByYear[selYear].orEmpty()
    item(key = "d:t") { SectionTitle("Bens e Direitos — 31/12") }
    if (years.size > 1) item(key = "d:y") {
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            items(years, key = { it }) { y -> SortChip("31/12/$y", y == selYear) { onYear(y) } }
        }
    }
    if (holdings.isEmpty()) item(key = "d:e") { EmptyLine("Nenhuma posição com custo em 31/12/$selYear.") }
    items(holdings, key = { "h:${it.year}:${it.asset}" }) { row ->
        CpCard(Modifier.padding(bottom = 10.dp)) {
            Text("${row.symbol} · grupo ${row.group} · código ${row.code}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(row.codeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            KeyValue("Quantidade", Fmt.qty(row.qty))
            KeyValue("Situação em 31/12/${row.year}", TaxEngine.brl(row.costBrl))
            if (row.belowThreshold) KeyValue("Declaração", "Facultativa (abaixo de ${TaxEngine.brl(r.rules.threshold())})")
            if (row.estimated) Text("Custo estimado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            Text(row.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
    item(key = "d:g") {
        val taxable = r.months.filter { !it.exempt && it.month.year == selYear }
        CpCard(Modifier.padding(top = 4.dp)) {
            Text("Ganho de capital (GCAP)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            if (taxable.isEmpty()) Text("Nenhum mês tributável em $selYear.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            taxable.forEach { m -> StatRow(m.month.toString(), TaxEngine.brl(m.taxableGain), "DARF ${r.rules.darfCode} · ${TaxEngine.brl(m.suggestedTax)}") }
            Text("Meses isentos: ganho informado em Rendimentos isentos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
    item(key = "d:s") {
        val total = r.stakingIncome.filter { it.date.year == selYear }.fold(BigDecimal.ZERO) { a, s -> a + (s.valueBrl ?: BigDecimal.ZERO) }
        CpCard(Modifier.padding(top = 12.dp)) {
            Text("Rendimentos de staking", style = MaterialTheme.typography.titleSmall)
            StatRow("Total em $selYear", TaxEngine.brl(total))
        }
    }
    item(key = "d:n") {
        Spacer(Modifier.height(12.dp))
        Text(r.rules.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun LazyListScope.exportar(r: TaxReport, selYear: Int, trades: List<ExchangeTrade>, canSave: Boolean, msg: String?,
                                   onCsv: () -> Unit, onPdf: () -> Unit, onImport: () -> Unit, onClear: () -> Unit) {
    item(key = "e:x") {
        CpCard {
            Text("Informe $selYear", style = MaterialTheme.typography.titleSmall)
            Text("Bens e Direitos, lotes, vendas, transferências e staking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCsv, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp), enabled = canSave, colors = cpButtonColors()) {
                    Icon(Icons.Rounded.TableChart, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("CSV", maxLines = 1)
                }
                OutlinedButton(onClick = onPdf, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp), enabled = canSave) {
                    Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("PDF", maxLines = 1)
                }
            }
        }
    }
    item(key = "e:i") {
        CpCard(Modifier.padding(top = 12.dp)) {
            Text("Extratos de corretora", style = MaterialTheme.typography.titleSmall)
            Text("CSV da Binance, Coinbase, Mercado Bitcoin, Foxbit ou outra corretora.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onImport, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp), colors = cpButtonColors()) {
                Icon(Icons.Rounded.FileUpload, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Importar CSV", maxLines = 1)
            }
            msg?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
            val byEx = trades.groupBy { it.exchange }
            byEx.forEach { (ex, list) ->
                val buys = list.count { it.side == TradeSide.BUY }
                StatRow(ex, "${list.size}", "$buys compras · ${list.size - buys} vendas · ${dateOf(list.minOf { it.t })} a ${dateOf(list.maxOf { it.t })}")
            }
            if (trades.isNotEmpty()) TextButton(onClick = onClear, Modifier.fillMaxWidth()) { Text("Remover extratos importados") }
        }
    }
    item(key = "e:n") {
        SectionTitle("Notas")
        r.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp)) }
    }
}
