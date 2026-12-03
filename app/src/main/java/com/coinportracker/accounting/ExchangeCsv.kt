package com.coinportracker.accounting

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

enum class TradeSide { BUY, SELL }

/**
 * Compra ou venda importada de um extrato de corretora. [quoteTotal] é o valor pago (compra) ou recebido (venda),
 * já com a taxa quando o extrato informa, na moeda [quote] (BRL, USD, USDT…).
 */
@Serializable
data class ExchangeTrade(
    val t: Long,
    val symbol: String,
    val side: TradeSide,
    val qty: String,
    val quote: String,
    val quoteTotal: String,
    val fee: String = "0",
    val exchange: String,
    val ref: String,
) {
    fun qtyBd(): BigDecimal = qty.toBigDecimalOrNull() ?: BigDecimal.ZERO
    fun totalBd(): BigDecimal = quoteTotal.toBigDecimalOrNull() ?: BigDecimal.ZERO
    /** Identidade estável para não importar a mesma linha duas vezes. */
    val key: String get() = "$exchange|$t|$symbol|$side|${qtyBd().stripTrailingZeros().toPlainString()}|${totalBd().stripTrailingZeros().toPlainString()}"
}

data class CsvImport(
    val format: String,
    val trades: List<ExchangeTrade>,
    val skipped: Int,
    val error: String? = null,
)

/**
 * Leitura de extratos de compra e venda em CSV.
 *
 * Formatos reconhecidos pelo cabeçalho:
 * - Binance — histórico de negociações spot (`Date(UTC), Pair, Side, Price, Executed, Amount, Fee`) e o modelo antigo
 *   (`Date(UTC), Market, Type, Price, Amount, Total, Fee, Fee Coin`);
 * - Binance — compras com cartão/Pix (`Date(UTC), Method, Amount, Price, Fees, Final Amount, Status, …`);
 * - Coinbase — relatório de transações (`Timestamp, Transaction Type, Asset, Quantity Transacted, …, Total (inclusive of fees and/or spread), …`);
 * - Genérico — qualquer planilha com colunas de data, tipo (compra/venda), ativo, quantidade e total, com nomes em
 *   português ou inglês (é o caminho usado para Mercado Bitcoin, Foxbit e outras corretoras).
 */
object ExchangeCsv {
    private const val MAX_BYTES = 8 * 1024 * 1024
    private val QUOTES = listOf("BRL", "USDT", "USDC", "FDUSD", "BUSD", "USD", "BTC", "ETH", "BNB", "EUR")

    fun parse(text: String, fileName: String = "", zone: ZoneId = ZoneId.of("America/Sao_Paulo")): CsvImport {
        if (text.length > MAX_BYTES) return CsvImport("", emptyList(), 0, "Arquivo grande demais.")
        val lines = text.removePrefix("\uFEFF").lines().map { it.trimEnd('\r') }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return CsvImport("", emptyList(), 0, "Arquivo vazio.")
        // Coinbase coloca linhas de título antes do cabeçalho
        val headerIdx = lines.indexOfFirst { l -> val n = norm(l); HEADER_HINTS.count { n.contains(it) } >= 3 }.takeIf { it >= 0 } ?: 0
        val delim = detectDelimiter(lines[headerIdx])
        val header = split(lines[headerIdx], delim).map { norm(it) }
        val rows = lines.drop(headerIdx + 1).map { split(it, delim) }
        val lname = fileName.lowercase()
        return when {
            "date(utc)" in header && ("pair" in header || "market" in header) && ("side" in header || "type" in header) -> binanceSpot(header, rows)
            "date(utc)" in header && "method" in header && "final amount" in header -> binanceBuy(header, rows)
            "transaction type" in header && "asset" in header && header.any { it.startsWith("quantity transacted") } -> coinbase(header, rows, zone)
            else -> generic(header, rows, zone, when {
                "mercado" in lname || "mb_" in lname || lname.startsWith("mb") -> "Mercado Bitcoin"
                "foxbit" in lname -> "Foxbit"
                "binance" in lname -> "Binance"
                "coinbase" in lname -> "Coinbase"
                else -> "Corretora"
            })
        }
    }

    private val HEADER_HINTS = listOf("date", "data", "timestamp", "asset", "ativo", "moeda", "quant", "amount", "total", "side", "tipo", "type", "pair", "par", "valor", "price", "preço", "preco")

    // ---------------- Binance ----------------
    private fun binanceSpot(h: List<String>, rows: List<List<String>>): CsvImport {
        val iDate = h.indexOf("date(utc)")
        val iPair = h.indexOf("pair").takeIf { it >= 0 } ?: h.indexOf("market")
        val iSide = h.indexOf("side").takeIf { it >= 0 } ?: h.indexOf("type")
        val newer = "executed" in h
        val iQty = if (newer) h.indexOf("executed") else h.indexOf("amount")
        val iTot = if (newer) h.indexOf("amount") else h.indexOf("total")
        val iFee = h.indexOf("fee")
        val iFeeCoin = h.indexOf("fee coin")
        val out = ArrayList<ExchangeTrade>(); var skipped = 0
        for (r in rows) {
            val t = parseDate(r.getOrNull(iDate), ZoneOffset.UTC) ?: run { skipped++; null } ?: continue
            val pair = r.getOrNull(iPair)?.uppercase()?.replace("/", "")?.replace("-", "")?.trim().orEmpty()
            val quote = QUOTES.firstOrNull { pair.endsWith(it) && pair.length > it.length } ?: run { skipped++; null } ?: continue
            val base = pair.removeSuffix(quote)
            val side = side(r.getOrNull(iSide)) ?: run { skipped++; null } ?: continue
            val qty = num(r.getOrNull(iQty)) ?: run { skipped++; null } ?: continue
            val tot = num(r.getOrNull(iTot)) ?: run { skipped++; null } ?: continue
            val feeRaw = r.getOrNull(iFee).orEmpty()
            val feeCoin = r.getOrNull(iFeeCoin)?.uppercase()?.trim() ?: feeRaw.uppercase().filter { it.isLetter() }
            val fee = num(feeRaw) ?: BigDecimal.ZERO
            // taxa na moeda de cotação entra no custo (compra) ou sai do recebido (venda); taxa no ativo reduz a quantidade
            var q = qty; var total = tot
            if (feeCoin == quote) total = if (side == TradeSide.BUY) total + fee else total - fee
            else if (feeCoin == base && side == TradeSide.BUY) q = q - fee
            if (q.signum() <= 0 || total.signum() <= 0) { skipped++; continue }
            out += ExchangeTrade(t, base, side, q.toPlainString(), quote, total.toPlainString(), fee.toPlainString(), "Binance", "binance:${r.joinToString("|").hashCode()}")
        }
        return CsvImport("Binance", out, skipped)
    }

    private fun binanceBuy(h: List<String>, rows: List<List<String>>): CsvImport {
        val iDate = h.indexOf("date(utc)"); val iAmt = h.indexOf("amount"); val iFinal = h.indexOf("final amount")
        val iStatus = h.indexOf("status"); val iFees = h.indexOf("fees")
        val out = ArrayList<ExchangeTrade>(); var skipped = 0
        for (r in rows) {
            val status = r.getOrNull(iStatus)?.lowercase().orEmpty()
            if (status.isNotEmpty() && status !in setOf("completed", "successful", "success", "concluído", "concluido")) { skipped++; continue }
            val t = parseDate(r.getOrNull(iDate), ZoneOffset.UTC) ?: run { skipped++; null } ?: continue
            val paid = r.getOrNull(iAmt).orEmpty(); val got = r.getOrNull(iFinal).orEmpty()
            val quote = paid.uppercase().filter { it.isLetter() }.ifBlank { "BRL" }
            val base = got.uppercase().filter { it.isLetter() }
            val total = num(paid); val qty = num(got)
            if (base.isBlank() || total == null || qty == null || qty.signum() <= 0) { skipped++; continue }
            val fee = num(r.getOrNull(iFees)) ?: BigDecimal.ZERO
            out += ExchangeTrade(t, base, TradeSide.BUY, qty.toPlainString(), quote, total.toPlainString(), fee.toPlainString(), "Binance", "binance-buy:${r.joinToString("|").hashCode()}")
        }
        return CsvImport("Binance", out, skipped)
    }

    // ---------------- Coinbase ----------------
    private fun coinbase(h: List<String>, rows: List<List<String>>, zone: ZoneId): CsvImport {
        val iT = h.indexOf("timestamp"); val iType = h.indexOf("transaction type"); val iAsset = h.indexOf("asset")
        val iQty = h.indexOfFirst { it.startsWith("quantity transacted") }
        val iCur = h.indexOfFirst { it == "spot price currency" || it == "price currency" }
        val iTot = h.indexOfFirst { it.startsWith("total (inclusive") }
        val iSub = h.indexOf("subtotal")
        val iFee = h.indexOfFirst { it.startsWith("fees") }
        val out = ArrayList<ExchangeTrade>(); var skipped = 0
        for (r in rows) {
            val type = r.getOrNull(iType)?.lowercase().orEmpty()
            val side = when {
                type.endsWith("buy") -> TradeSide.BUY
                type.endsWith("sell") -> TradeSide.SELL
                else -> { skipped++; null }
            } ?: continue
            val t = parseDate(r.getOrNull(iT), zone) ?: run { skipped++; null } ?: continue
            val sym = r.getOrNull(iAsset)?.trim()?.uppercase().orEmpty()
            val qty = num(r.getOrNull(iQty))?.abs()
            val total = (num(r.getOrNull(iTot)) ?: num(r.getOrNull(iSub)))?.abs()
            val quote = r.getOrNull(iCur)?.trim()?.uppercase()?.ifBlank { null } ?: currencyOf(r.getOrNull(iTot)) ?: "USD"
            if (sym.isBlank() || qty == null || total == null || qty.signum() <= 0) { skipped++; continue }
            out += ExchangeTrade(t, sym, side, qty.toPlainString(), quote, total.toPlainString(), (num(r.getOrNull(iFee))?.abs() ?: BigDecimal.ZERO).toPlainString(), "Coinbase", "coinbase:${r.joinToString("|").hashCode()}")
        }
        return CsvImport("Coinbase", out, skipped)
    }

    // ---------------- Genérico ----------------
    private fun col(h: List<String>, vararg names: String): Int {
        for (n in names) { val i = h.indexOf(n); if (i >= 0) return i }
        for (n in names) { val i = h.indexOfFirst { it.startsWith(n) }; if (i >= 0) return i }
        return -1
    }

    private fun generic(h: List<String>, rows: List<List<String>>, zone: ZoneId, label: String): CsvImport {
        val iDate = col(h, "data/hora", "data e hora", "data", "date", "datetime", "timestamp", "horario", "hora")
        val iSide = col(h, "tipo de operacao", "operacao", "lado", "tipo", "side", "type", "natureza")
        val iAsset = col(h, "ativo", "criptomoeda", "moeda", "asset", "coin", "currency", "simbolo", "symbol")
        val iPair = col(h, "par", "pair", "mercado", "market", "instrumento")
        val iQty = col(h, "quantidade", "qtd", "qtde", "quantity", "executado", "executed", "volume", "amount")
        val iTot = col(h, "valor total", "total (brl)", "total brl", "total", "valor", "subtotal", "montante")
        val iPrice = col(h, "preco unitario", "preco", "price", "cotacao")
        val iFee = col(h, "taxa", "tarifa", "fee", "comissao")
        val iQuote = col(h, "moeda de cotacao", "quote", "moeda base")
        if (iDate < 0 || iQty < 0 || (iAsset < 0 && iPair < 0) || (iTot < 0 && iPrice < 0)) {
            return CsvImport(label, emptyList(), rows.size, "Colunas não reconhecidas. O arquivo precisa ter data, tipo (compra/venda), ativo, quantidade e valor total.")
        }
        val out = ArrayList<ExchangeTrade>(); var skipped = 0
        for (r in rows) {
            val t = parseDate(r.getOrNull(iDate), zone) ?: run { skipped++; null } ?: continue
            val sideCell = r.getOrNull(iSide)
            val side = side(sideCell) ?: run { skipped++; null } ?: continue
            var quote = r.getOrNull(iQuote)?.uppercase()?.trim()?.ifBlank { null }
            var sym = r.getOrNull(iAsset)?.uppercase()?.trim()?.ifBlank { null }
            if (iPair >= 0) {
                val pair = r.getOrNull(iPair)?.uppercase()?.replace("-", "/")?.replace("_", "/")?.trim().orEmpty()
                if ("/" in pair) { sym = sym ?: pair.substringBefore('/'); quote = quote ?: pair.substringAfter('/') }
                else QUOTES.firstOrNull { pair.endsWith(it) && pair.length > it.length }?.let { q -> sym = sym ?: pair.removeSuffix(q); quote = quote ?: q }
            }
            sym = sym?.filter { it.isLetterOrDigit() }
            val qty = num(r.getOrNull(iQty))?.abs()
            val price = num(r.getOrNull(iPrice))?.abs()
            var total = num(r.getOrNull(iTot))?.abs() ?: if (qty != null && price != null) qty.multiply(price) else null
            val fee = num(r.getOrNull(iFee))?.abs() ?: BigDecimal.ZERO
            if (sym.isNullOrBlank() || qty == null || total == null || qty.signum() <= 0 || total.signum() <= 0) { skipped++; continue }
            quote = quote ?: currencyOf(r.getOrNull(iTot)) ?: "BRL"
            if (iTot < 0 && fee.signum() > 0) total = if (side == TradeSide.BUY) total + fee else total - fee
            out += ExchangeTrade(t, sym!!, side, qty.toPlainString(), quote!!, total.toPlainString(), fee.toPlainString(), label, "${label.lowercase()}:${r.joinToString("|").hashCode()}")
        }
        return CsvImport(label, out, skipped)
    }

    // ---------------- utilidades ----------------
    internal fun norm(s: String): String = java.text.Normalizer.normalize(s.trim().trim('"').lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("\\s+"), " ")

    private fun side(s: String?): TradeSide? {
        val v = norm(s ?: return null)
        return when {
            v.startsWith("compra") || v == "buy" || v == "c" || v == "bid" || v.contains("buy") || v.contains("compra") -> TradeSide.BUY
            v.startsWith("venda") || v == "sell" || v == "v" || v == "ask" || v.contains("sell") || v.contains("venda") -> TradeSide.SELL
            else -> null
        }
    }

    private fun currencyOf(s: String?): String? {
        val v = s?.uppercase() ?: return null
        return when {
            "R$" in v || "BRL" in v -> "BRL"
            "US$" in v || "USD" in v || v.trim().startsWith("$") -> "USD"
            else -> null
        }
    }

    private fun detectDelimiter(line: String): Char {
        val c = listOf(';', ',', '\t').maxByOrNull { d -> line.count { it == d } } ?: ','
        return if (line.count { it == c } == 0) ',' else c
    }

    internal fun split(line: String, d: Char): List<String> {
        val out = ArrayList<String>(); val sb = StringBuilder(); var q = false; var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && q && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                ch == '"' -> q = !q
                ch == d && !q -> { out += sb.toString().trim(); sb.setLength(0) }
                else -> sb.append(ch)
            }
            i++
        }
        out += sb.toString().trim()
        return out
    }

    /** Número com ou sem sufixo de moeda, em formato brasileiro (1.234,56) ou internacional (1,234.56). */
    internal fun num(s: String?): BigDecimal? {
        var v = s?.trim()?.uppercase() ?: return null
        v = v.replace("R$", "").replace("US$", "").replace("$", "").filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
        if (v.isBlank() || v == "-") return null
        val lastDot = v.lastIndexOf('.'); val lastComma = v.lastIndexOf(',')
        v = when {
            lastDot >= 0 && lastComma >= 0 -> if (lastComma > lastDot) v.replace(".", "").replace(',', '.') else v.replace(",", "")
            lastComma >= 0 -> if (v.count { it == ',' } == 1) v.replace(',', '.') else v.replace(",", "")
            lastDot >= 0 && v.count { it == '.' } > 1 -> v.replace(".", "")
            else -> v
        }
        return v.toBigDecimalOrNull()
    }

    private val DATE_FORMATS = listOf(
        "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd'T'HH:mm:ss", "yyyy/MM/dd HH:mm:ss",
        "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy HH:mm", "dd/MM/yy HH:mm:ss", "dd/MM/yy HH:mm", "dd-MM-yyyy HH:mm:ss",
    ).map { DateTimeFormatter.ofPattern(it) }
    private val DAY_FORMATS = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd/MM/yy", "dd-MM-yyyy").map { DateTimeFormatter.ofPattern(it) }

    internal fun parseDate(s: String?, zone: ZoneId): Long? {
        var v = s?.trim()?.trim('"') ?: return null
        if (v.isEmpty()) return null
        v.toLongOrNull()?.let { n -> return if (n > 10_000_000_000L) n else n * 1000 }
        val utc = v.endsWith(" UTC") || v.endsWith("Z")
        v = v.removeSuffix(" UTC").removeSuffix("Z").trim()
        val explicitOffset = Regex("[T ]\\d{2}:\\d{2}(:\\d{2}(\\.\\d+)?)?[+-]\\d{2}:?\\d{2}$").containsMatchIn(v)
        if (explicitOffset) runCatching { return OffsetDateTime.parse(v.replace(' ', 'T')).toInstant().toEpochMilli() }
        val z = if (utc) ZoneOffset.UTC else zone
        val noFrac = v.replace(Regex("\\.\\d+$"), "")
        for (f in DATE_FORMATS) runCatching { return LocalDateTime.parse(noFrac, f).atZone(z).toInstant().toEpochMilli() }
        for (f in DAY_FORMATS) runCatching { return LocalDate.parse(noFrac, f).atStartOfDay(z).toInstant().toEpochMilli() }
        return null
    }
}
