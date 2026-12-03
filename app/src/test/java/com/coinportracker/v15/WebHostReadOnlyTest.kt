package com.coinportracker.v15

import com.coinportracker.webhost.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/**
 * 15.0: o painel no PC é estritamente de leitura. Nenhum endpoint de escrita existe: todo método diferente de GET/HEAD
 * na API devolve 405, o roteador nunca chama a fonte de dados em pedidos de escrita e o front-end só envia POST
 * para parear e sair (sessão do navegador, não dados do app).
 */
class WebHostReadOnlyTest {
    private var now = 1_000_000L
    private val hosts = setOf("192.168.0.2:8787")
    private val calls = mutableListOf<String>()

    private fun setup(): Pair<WebRouter, String> {
        val a = WebAuth(clock = { now }).apply { requireApproval = false }
        val r = WebRouter(a, WebData { e, _ -> calls += e; """{"ok":true}""" },
            assets = { "x".toByteArray() }, allowedHosts = { hosts }, clock = { now })
        val code = a.newCode()
        val ok = r.handle(HttpRequest("POST", "/auth/pair", emptyMap(), mapOf("host" to "192.168.0.2:8787", "origin" to "http://192.168.0.2:8787", "content-type" to "application/json"), """{"code":"$code"}""".toByteArray()), "192.168.0.9")
        assertEquals(200, ok.status)
        return r to ok.headers["Set-Cookie"]!!.substringAfter("cpt_s=").substringBefore(';')
    }

    private fun req(method: String, path: String, token: String, body: String = "{}") = HttpRequest(method, path, emptyMap(),
        mapOf("host" to "192.168.0.2:8787", "origin" to "http://192.168.0.2:8787", "content-type" to "application/json", "x-requested-with" to "cpt", "cookie" to "cpt_s=$token"), body.toByteArray())

    @Test fun everyApiResourceIsGetOnlyAndWritesNeverReachData() {
        val (r, token) = setup()
        val paths = WebRouter.API.map { "/api/v1/$it" } + listOf("/api/v1/session", "/api/v1/settings", "/api/v1/wallets/add", "/api/v1/wallets/delete", "/api/v1/refresh", "/api/v1/sync")
        for (p in paths) for (m in listOf("POST", "PUT", "PATCH", "DELETE")) {
            calls.clear()
            val res = r.handle(req(m, p, token), "192.168.0.9")
            assertEquals("$m $p", 405, res.status)
            assertEquals("Allow de $m $p", "GET", res.headers["Allow"])
            assertTrue("$m $p não pode tocar nos dados", calls.isEmpty())
        }
        // leitura continua funcionando com sessão
        for (name in WebRouter.API) assertEquals(name, 200, r.handle(req("GET", "/api/v1/$name", token), "192.168.0.9").status)
    }

    @Test fun apiSurfaceIsTheKnownReadSet() {
        assertEquals(setOf("summary", "assets", "allocation", "staking", "activity", "chart", "wallets", "pnl", "meta", "asset", "goals", "accounting"), WebRouter.API)
        val verbs = Regex("^(add|delete|remove|update|set|save|create|import|refresh|sync|write|clear|reset|toggle|post|put)", RegexOption.IGNORE_CASE)
        WebRouter.API.forEach { assertFalse("recurso com nome de escrita: $it", verbs.containsMatchIn(it)) }
    }

    @Test fun unknownOrNestedPathsAreNotFound() {
        val (r, token) = setup()
        listOf("/api/v1/wallets/1", "/api/v1/accounting/import", "/api/v1/goals/set", "/api/v2/summary").forEach {
            assertEquals(it, 404, r.handle(req("GET", it, token), "192.168.0.9").status)
        }
    }

    @Test fun staticFilesAreGetOnly() {
        val (r, token) = setup()
        listOf("/", "/index.html", "/app.js", "/app.css", "/icon.svg", "/icons/sol.png", "/icons/btc.png").forEach { p ->
            assertEquals(p, 405, r.handle(req("POST", p, token), "192.168.0.9").status)
            assertEquals(p, 405, r.handle(req("PUT", p, token), "192.168.0.9").status)
        }
    }

    private fun asset(name: String): String {
        val f = listOf(File("src/main/assets/web/$name"), File("app/src/main/assets/web/$name")).first { it.exists() }
        return f.readText()
    }

    @Test fun frontEndOnlyPostsToPairAndLogout() {
        val js = asset("app.js")
        val posts = Regex("method:\\s*\"(POST|PUT|PATCH|DELETE)\"").findAll(js).count()
        assertEquals("só pareamento e saída usam POST", 2, posts)
        assertTrue(js.contains("fetch(\"/auth/logout\""))
        assertTrue(js.contains("/auth/pair"))
        assertFalse("nenhuma escrita na API", Regex("method:\\s*\"(PUT|PATCH|DELETE)\"").containsMatchIn(js))
        // todas as chamadas de API são GET por req()
        Regex("/api/v1/([a-z]+)").findAll(js).map { it.groupValues[1] }.toSet().forEach {
            assertTrue("API desconhecida no front-end: $it", it in WebRouter.API || it == "session")
        }
    }

    @Test fun dashboardHasDesktopViewsAndNoThemeOrDataControls() {
        val html = asset("index.html")
        listOf("overview", "charts", "allocation", "assets", "wallets", "activity", "pnl", "accounting", "goals").forEach {
            assertTrue("vista $it", html.contains("data-view=\"$it\""))
        }
        assertFalse(html.contains("theme-chip"))
        assertFalse(html.contains("<form") && html.indexOf("<form") != html.indexOf("<form id=\"pairForm\""))
        assertTrue(html.contains("Somente leitura"))
    }
}
