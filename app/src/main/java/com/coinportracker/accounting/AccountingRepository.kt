package com.coinportracker.accounting

import com.coinportracker.database.AppDatabase
import com.coinportracker.database.MarketCacheEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Compras e vendas importadas de extratos (guardadas cifradas no banco local e incluídas no backup completo). */
class AccountingRepository(private val db: AppDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    val trades: Flow<List<ExchangeTrade>> = db.marketCache().observe(TRADES_KEY).map { decode(it?.json) }

    data class ImportResult(val format: String, val added: Int, val duplicates: Int, val skipped: Int, val error: String?)

    suspend fun import(text: String, fileName: String): ImportResult {
        val p = ExchangeCsv.parse(text, fileName)
        if (p.error != null && p.trades.isEmpty()) return ImportResult(p.format, 0, 0, p.skipped, p.error)
        val cur = decode(db.marketCache().get(TRADES_KEY)?.json)
        val merged = merge(cur, p.trades)
        save(merged)
        val added = merged.size - cur.size
        return ImportResult(p.format, added, p.trades.size - added, p.skipped, null)
    }

    suspend fun clear() = db.marketCache().delete(TRADES_KEY)

    private suspend fun save(list: List<ExchangeTrade>) =
        db.marketCache().upsert(MarketCacheEntity(TRADES_KEY, encode(list), "CSV", clock()))

    companion object {
        const val TRADES_KEY = "acct:trades:v1"
        private val JSON = Json { ignoreUnknownKeys = true }
        private val SER = ListSerializer(ExchangeTrade.serializer())
        fun decode(json: String?): List<ExchangeTrade> = json?.let { runCatching { JSON.decodeFromString(SER, it) }.getOrNull() }.orEmpty()
        fun encode(list: List<ExchangeTrade>): String = JSON.encodeToString(SER, list)
        /** União sem repetir a mesma operação (mesma corretora, data, ativo, lado, quantidade e total). */
        fun merge(a: List<ExchangeTrade>, b: List<ExchangeTrade>): List<ExchangeTrade> {
            val seen = HashSet<String>(); val out = ArrayList<ExchangeTrade>()
            for (t in a + b) if (seen.add(t.key)) out += t
            return out.sortedBy { it.t }
        }
        fun mergeJson(existing: String?, incoming: String): String = encode(merge(decode(existing), decode(incoming)))
    }
}
