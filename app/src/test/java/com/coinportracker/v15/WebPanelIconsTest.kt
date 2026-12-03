package com.coinportracker.v15

import com.coinportracker.data.HubState
import com.coinportracker.onchain.AggregatedPortfolio
import com.coinportracker.onchain.AssetGroup
import com.coinportracker.onchain.Network
import com.coinportracker.onchain.Slice
import com.coinportracker.webhost.HttpRequest
import com.coinportracker.webhost.WebAuth
import com.coinportracker.webhost.WebData
import com.coinportracker.webhost.WebIcons
import com.coinportracker.webhost.WebRouter
import com.coinportracker.webhost.WebSnapshot
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.math.BigDecimal

/**
 * 15.0.1: o painel no PC mostra os logos das moedas (SOL, BTC e demais ativos conhecidos)
 * a partir de arquivos locais, com círculo de iniciais quando não há imagem.
 */
class WebPanelIconsTest {
    private val webDir = listOf(File("src/main/assets/web"), File("app/src/main/assets/web")).first { it.exists() }

    private fun assetGroup(key: String, symbol: String, name: String, net: Network, priceKey: String?, usd: Double = 100.0) =
        AssetGroup(key, symbol, name, net.iconUrl, BigDecimal.ONE, usd, 10.0, 1.0, listOf(net), priceKey, emptyList(), false, false)

    private fun hubOf(vararg assets: AssetGroup): HubState {
        val list = assets.toList()
        val total = list.sumOf { it.valueUsd }
        val byNet = list.groupBy { it.networks.first() }.map { (n, rows) ->
            val v = rows.sumOf { it.valueUsd }
            Slice(n.name, n.label, v, if (total > 0) v / total else 0.0, n.color)
        }
        val agg = AggregatedPortfolio(total, 0.0, 0.0, list, byNet, emptyList(), emptyList(), emptyList(), 0)
        return HubState(ready = true, agg = agg)
    }

    @Test fun bundledFilesExistAsPngAndMatchResolver() {
        assertTrue(WebIcons.files.contains("sol.png"))
        assertTrue(WebIcons.files.contains("btc.png"))
        for (name in WebIcons.files) {
            val f = File(webDir, "icons/$name")
            assertTrue("arquivo ausente: $name", f.isFile)
            assertTrue("$name pequeno demais", f.length() > 200)
            val head = f.inputStream().use { it.readNBytes(8) }
            assertArrayEquals("PNG inválido: $name", byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A), head)
        }
    }

    @Test fun solAndBtcResolveToLocalPathsAndUnknownGetsFallback() {
        assertEquals("/icons/sol.png", WebIcons.href(symbol = "SOL"))
        assertEquals("/icons/sol.png", WebIcons.href(symbol = "sol"))
        assertEquals("/icons/sol.png", WebIcons.href(key = "staked:solana"))
        assertEquals("/icons/sol.png", WebIcons.href(key = "cg:solana"))
        assertEquals("/icons/sol.png", WebIcons.href(priceKey = "coingecko:solana"))
        assertEquals("/icons/btc.png", WebIcons.href(symbol = "BTC"))
        assertEquals("/icons/btc.png", WebIcons.href(priceKey = "coingecko:bitcoin"))
        assertEquals("/icons/eth.png", WebIcons.href(symbol = "ETH"))
        assertEquals("/icons/usdc.png", WebIcons.href(symbol = "USDC"))
        assertEquals("/icons/jup.png", WebIcons.href(key = "cg:jupiter-exchange-solana"))
        assertEquals("/icons/sol.png", WebIcons.href(networkLabel = "Solana"))
        assertEquals("/icons/btc.png", WebIcons.href(networkLabel = "Bitcoin"))
        assertEquals("/icons/base.png", WebIcons.href(networkLabel = "Base"))
        assertNull(WebIcons.href(symbol = "BONK"))
        assertNull(WebIcons.href(symbol = "XYZ", key = "key:unknown-token"))
        assertTrue(WebIcons.field(symbol = "SOL").contains("\"/icons/sol.png\""))
        assertTrue(WebIcons.field(symbol = "BONK").endsWith("null") || WebIcons.field(symbol = "BONK").contains(":null"))
    }

    @Test fun snapshotPutsLocalIconsOnAssetsAllocationPnlAndWallets() {
        val h = hubOf(
            assetGroup("cg:solana", "SOL", "Solana", Network.SOLANA, "coingecko:solana", 800.0),
            assetGroup("cg:bitcoin", "BTC", "Bitcoin", Network.BITCOIN, "coingecko:bitcoin", 500.0),
            assetGroup("key:unknown", "BONK", "Bonk", Network.SOLANA, null, 20.0),
        )
        val assets = WebSnapshot.assets(h)
        assertTrue(assets.contains("\"symbol\":\"SOL\"") && assets.contains("\"icon\":\"/icons/sol.png\""))
        assertTrue(assets.contains("\"symbol\":\"BTC\"") && assets.contains("\"icon\":\"/icons/btc.png\""))
        assertTrue(assets.contains("\"symbol\":\"BONK\"") && assets.contains("\"icon\":null"))

        val alloc = WebSnapshot.allocation(h)
        assertTrue(alloc.contains("\"label\":\"SOL\"") && alloc.contains("\"/icons/sol.png\""))
        assertTrue(alloc.contains("\"label\":\"BTC\"") && alloc.contains("\"/icons/btc.png\""))
        assertTrue(alloc.contains("\"label\":\"Solana\"") && alloc.contains("\"/icons/sol.png\""))
        assertTrue(alloc.contains("\"label\":\"Bitcoin\"") && alloc.contains("\"/icons/btc.png\""))

        val a = WebSnapshot.asset(h, "cg:solana", emptyList())!!
        assertTrue(a.contains("\"icon\":\"/icons/sol.png\""))
        val btc = WebSnapshot.asset(h, "BTC", emptyList())!!
        assertTrue(btc.contains("\"icon\":\"/icons/btc.png\""))
    }

    @Test fun routerServesBundledIconsByGetOnlyAndBlocksTraversal() {
        var now = 1_000_000L
        val hosts = setOf("192.168.0.2:8787")
        val r = WebRouter(
            WebAuth(clock = { now }),
            WebData { _, _ -> "{}" },
            assets = { name -> File(webDir, name).takeIf { it.isFile }?.readBytes() },
            allowedHosts = { hosts },
            clock = { now },
        )
        fun req(method: String, path: String) = HttpRequest(
            method, path, emptyMap(),
            mapOf("host" to "192.168.0.2:8787"),
            ByteArray(0),
        )
        for (name in listOf("sol.png", "btc.png")) {
            val ok = r.handle(req("GET", "/icons/$name"), "192.168.0.9")
            assertEquals(name, 200, ok.status)
            assertEquals("image/png", ok.contentType)
            assertTrue(ok.body.size > 200)
            assertEquals(0x89.toByte(), ok.body[0])
            assertEquals("public, max-age=86400", ok.headers["Cache-Control"])
            val denied = r.handle(req("POST", "/icons/$name"), "192.168.0.9")
            assertEquals(405, denied.status)
            assertEquals("GET", denied.headers["Allow"])
        }
        assertEquals(404, r.handle(req("GET", "/icons/../index.html"), "192.168.0.9").status)
        assertEquals(404, r.handle(req("GET", "/icons/missing.png"), "192.168.0.9").status)
        assertEquals(404, r.handle(req("GET", "/icons/sol.png.txt"), "192.168.0.9").status)
    }

    @Test fun frontEndRendersIconsInEveryAssetViewAndKeepsFallback() {
        val js = File(webDir, "app.js").readText()
        assertTrue(js.contains("function coinMark"))
        assertTrue(js.contains("function assetCell"))
        assertTrue(js.contains("a.icon"))
        assertTrue(js.contains("s.icon"))
        assertTrue(js.contains("tx.icon"))
        assertTrue(js.contains("x.icon"))
        assertTrue(js.contains("it.icon"))
        assertTrue(js.contains("d.icon"))
        assertTrue(js.contains("sym-fallback"))
        assertTrue(js.contains("has-logo"))
        assertFalse("nenhuma URL remota de ícone no front", js.contains("coingecko.com"))
        val html = File(webDir, "index.html").readText()
        assertTrue(html.contains("id=\"drawerMark\""))
    }
}
