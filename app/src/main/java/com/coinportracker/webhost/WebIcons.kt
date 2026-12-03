package com.coinportracker.webhost

import com.coinportracker.onchain.Network

/**
 * Logos do painel no PC. SOL, BTC e os demais nativos/tokens frequentes vêm de arquivos locais
 * (`assets/web/icons`), as mesmas imagens CoinGecko já usadas no app, para funcionar offline.
 * Ativos sem arquivo embutido não recebem URL: o front-end mostra um círculo com as iniciais.
 */
object WebIcons {
    const val PREFIX = "/icons/"

    /** Arquivos presentes em `assets/web/icons` (só nomes simples, servidos por GET). */
    val files = setOf(
        "ada.png", "apt.png", "arb.png", "atom.png", "avax.png", "base.png", "bnb.png", "btc.png",
        "doge.png", "eth.png", "jup.png", "ltc.png", "near.png", "op.png", "pol.png", "sol.png",
        "steth.png", "sui.png", "ton.png", "trx.png", "usdc.png", "usdt.png", "xlm.png", "xrp.png",
    )

    private val extraSymbol = mapOf(
        "USDC" to "usdc.png",
        "USDT" to "usdt.png",
        "JUP" to "jup.png",
        "STETH" to "steth.png",
        "ARB" to "arb.png",
        "OP" to "op.png",
        "MATIC" to "pol.png",
        "WETH" to "eth.png",
    )

    private val extraCg = mapOf(
        "usd-coin" to "usdc.png",
        "tether" to "usdt.png",
        "jupiter-exchange-solana" to "jup.png",
        "staked-ether" to "steth.png",
        "polygon-ecosystem-token" to "pol.png",
        "matic-network" to "pol.png",
        "weth" to "eth.png",
        "arbitrum" to "arb.png",
        "optimism" to "op.png",
    )

    /** Logo do ativo nativo da rede (ETH nas L2, não o ícone da plataforma). */
    private fun nativeFile(n: Network): String? {
        val name = n.nativeSymbol.lowercase() + ".png"
        return name.takeIf { it in files }
    }

    /** Logo da rede (Base, Arbitrum, Optimism têm marca própria). */
    private fun networkFile(n: Network): String? = when (n) {
        Network.BASE -> "base.png"
        Network.ARBITRUM -> "arb.png"
        Network.OPTIMISM -> "op.png"
        else -> nativeFile(n)
    }

    private val bySymbol: Map<String, String> by lazy {
        buildMap {
            for (n in Network.entries) nativeFile(n)?.let { put(n.nativeSymbol.uppercase(), it) }
            putAll(extraSymbol)
        }
    }

    private val byCoingecko: Map<String, String> by lazy {
        buildMap {
            for (n in Network.entries) nativeFile(n)?.let { put(n.nativeCoingeckoId, it) }
            putAll(extraCg)
        }
    }

    private val byNetwork: Map<String, String> by lazy {
        buildMap {
            for (n in Network.entries) {
                val file = networkFile(n) ?: continue
                put(n.label, file)
                put(n.name, file)
                put(n.short, file)
            }
        }
    }

    fun href(
        symbol: String? = null,
        key: String? = null,
        priceKey: String? = null,
        networkLabel: String? = null,
    ): String? {
        val sym = symbol?.trim()?.uppercase()
        if (!sym.isNullOrEmpty()) bySymbol[sym]?.let { return PREFIX + it }
        cgId(key, priceKey)?.let { id -> byCoingecko[id]?.let { return PREFIX + it } }
        val net = networkLabel?.trim()
        if (!net.isNullOrEmpty()) {
            byNetwork[net]?.let { return PREFIX + it }
            Network.byName(net)?.let { n -> byNetwork[n.label] }?.let { return PREFIX + it }
        }
        return null
    }

    /** Trecho JSON `,"icon":"/icons/sol.png"` ou `,"icon":null`. */
    fun field(
        symbol: String? = null,
        key: String? = null,
        priceKey: String? = null,
        networkLabel: String? = null,
    ): String = ",\"icon\":" + WebJson.str(href(symbol, key, priceKey, networkLabel))

    fun isBundledName(name: String): Boolean = name in files

    private fun cgId(key: String?, priceKey: String?): String? {
        fun parse(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val s = raw.trim()
            return when {
                s.startsWith("coingecko:") -> s.removePrefix("coingecko:")
                s.startsWith("cg:") -> s.removePrefix("cg:")
                s.startsWith("staked:") -> s.removePrefix("staked:")
                else -> null
            }?.lowercase()?.takeIf { it.isNotEmpty() }
        }
        return parse(priceKey) ?: parse(key)
    }
}
