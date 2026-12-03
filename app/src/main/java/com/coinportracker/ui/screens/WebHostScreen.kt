package com.coinportracker.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.coinportracker.core.Fmt
import com.coinportracker.settings.WebHostPrefs
import com.coinportracker.ui.theme.GlassTier
import com.coinportracker.ui.theme.LocalExtra
import com.coinportracker.ui.theme.liquidGlass
import com.coinportracker.webhost.HttpRequest
import com.coinportracker.webhost.WebHostController
import com.coinportracker.webhost.WebHostService
import com.coinportracker.webhost.WebRouter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Web Host v11.0 — Painel executivo no navegador do PC (somente leitura na rede local).
 */
@Composable
fun WebHostScreen(vm: com.coinportracker.ui.UiModel, nav: NavHostController) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    val extra = LocalExtra.current
    val hub by vm.hub.collectAsStateWithLifecycle()
    val settings = hub.settings
    val st by WebHostController.state.collectAsStateWithLifecycle()
    val p = settings.web

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(st.running, st.codeExpiresAt) {
        while (st.running) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    var copiedLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedLabel) {
        if (copiedLabel != null) {
            delay(2_000)
            copiedLabel = null
        }
    }

    var showPreview by remember { mutableStateOf(false) }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        WebHostService.start(ctx)
    }

    fun saveWeb(transform: (WebHostPrefs) -> WebHostPrefs) {
        vm.updateSettings { cur ->
            val next = transform(cur.web)
            WebHostController.applyPrefs(ctx, next)
            cur.copy(web = next)
        }
    }

    Column(Modifier.fillMaxSize()) {
        V2TopBar("Web Host (PC)", { nav.popBackStack() })
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Hero Status & Power Card
            Column(
                Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(24.dp), GlassTier.HERO, if (st.running) extra.gain else Color.Unspecified)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (st.running) extra.gain else if (st.starting) extra.warn else MaterialTheme.colorScheme.outline)
                        )
                        Text(
                            when {
                                st.running -> "Online · Somente leitura"
                                st.starting -> "Iniciando servidor…"
                                else -> "Desligado"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (st.running) {
                        Text("${st.devices.size} sessão(ões)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                st.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = extra.loss)
                }
                if (!st.running && st.stoppedReason != null) {
                    Text(st.stoppedReason!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (st.running) {
                    val primaryUrl = st.url()
                    if (primaryUrl != null) {
                        UrlCopyRow("Endereço IP (Wi-Fi)", primaryUrl, copiedLabel == primaryUrl) {
                            clip.setText(AnnotatedString(primaryUrl))
                            copiedLabel = primaryUrl
                        }
                    }
                    if (p.mdns) {
                        val mdnsUrl = st.mdnsUrl
                        UrlCopyRow("Nome local (mDNS)", mdnsUrl, copiedLabel == mdnsUrl) {
                            clip.setText(AnnotatedString(mdnsUrl))
                            copiedLabel = mdnsUrl
                        }
                    }
                } else {
                    Text(
                        "Abra o portfólio completo no navegador do seu computador pela mesma rede Wi-Fi, com sincronização automática e zero risco às suas chaves.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = {
                        if (st.running || st.starting) {
                            WebHostService.stop(ctx)
                        } else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            WebHostService.start(ctx)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (st.running || st.starting) extra.loss else MaterialTheme.colorScheme.primary
                    ),
                ) {
                    Text(
                        if (st.running || st.starting) "Desligar Web Host" else "Ligar Web Host",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // 2. Pairing Code & QR Code
            if (st.running) {
                val pairUrl = st.pairUrl() ?: st.url()
                var qr by remember(pairUrl) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
                LaunchedEffect(pairUrl) {
                    if (pairUrl != null) {
                        qr = withContext(Dispatchers.Default) {
                            runCatching { com.coinportracker.receive.QrEncoder.encode(pairUrl, 480).asImageBitmap() }.getOrNull()
                        }
                    }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(22.dp), GlassTier.CARD)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pareamento rápido", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { WebHostController.newCode(ctx) }) {
                            Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Novo código")
                        }
                    }

                    val code = st.code
                    val remSec = ((st.codeExpiresAt - now) / 1000L).coerceAtLeast(0L)
                    if (code != null && remSec > 0) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable { clip.setText(AnnotatedString(code)); copiedLabel = code }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                code.chunked(3).joinToString(" "),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                            )
                            Text(
                                if (copiedLabel == code) "Copiado!" else "Expira em ${remSec}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (copiedLabel == code) extra.gain else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (remSec / 120f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                        )
                    } else {
                        Text("Código expirado. Toque em \"Novo código\" para gerar outro.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (qr != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .padding(6.dp)
                            ) {
                                Image(qr!!, contentDescription = "QR Code do Web Host", modifier = Modifier.fillMaxSize())
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Abrir via QR Code", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Escaneie com outro aparelho ou copie o endereço acima no navegador do PC.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 3. Pending Approvals
            if (st.pending.isNotEmpty()) {
                Group("Pedidos aguardando aprovação") {
                    st.pending.forEach { req ->
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${req.name} (${req.ip})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { WebHostController.approve(ctx, req.id) }, modifier = Modifier.weight(1f)) { Text("Aprovar") }
                                OutlinedButton(onClick = { WebHostController.deny(ctx, req.id) }, modifier = Modifier.weight(1f)) { Text("Recusar") }
                            }
                        }
                    }
                }
            }

            // 4. Connected & Blocked Devices
            if (st.devices.isNotEmpty() || st.blocked.isNotEmpty()) {
                Group("Aparelhos e bloqueios") {
                    st.devices.forEach { dev ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("${dev.ip} · expira ${Fmt.date(dev.expiresAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { WebHostController.revoke(ctx, dev.id) }) { Text("Revogar") }
                            TextButton(onClick = { WebHostController.block(ctx, dev.ip) }) { Text("Bloquear", color = extra.loss) }
                        }
                    }
                    if (st.devices.size > 1) {
                        TextButton(
                            onClick = { WebHostController.revokeAll(ctx) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Encerrar todas as sessões", color = extra.loss) }
                    }
                    st.blocked.forEach { ip ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Bloqueado: $ip", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = extra.loss)
                            TextButton(onClick = { WebHostController.unblock(ctx, ip) }) { Text("Desbloquear") }
                        }
                    }
                }
            }

            // 5. Painel no navegador
            Group("Painel no navegador") {
                SwitchRow(
                    title = "Manter conexão ativa em segundo plano",
                    sub = "Usa WakeLock e Wi-Fi Lock para o link não cair com a tela desligada.",
                    checked = p.keepAwake,
                    onChange = { v -> saveWeb { it.copy(keepAwake = v) } },
                )
                ChoiceRow(
                    title = "Velocidade de atualização no PC",
                    options = WebHostPrefs.REFRESH_CHOICES,
                    selected = p.refreshSec,
                    label = { "${it} s" },
                    onSelect = { v -> saveWeb { it.copy(refreshSec = v) } },
                )
                ChoiceRow(
                    title = "Tema padrão do terminal web",
                    options = WebHostPrefs.THEME_CHOICES,
                    selected = p.webTheme,
                    label = ::webThemeLabel,
                    onSelect = { v -> saveWeb { it.copy(webTheme = v) } },
                )
                SwitchRow(
                    title = "Ocultar valores por padrão no PC",
                    sub = "Mascara saldos automaticamente ao abrir o painel.",
                    checked = p.webHideValues,
                    onChange = { v -> saveWeb { it.copy(webHideValues = v) } },
                )
                SwitchRow(
                    title = "Exibir aba Carteiras",
                    sub = "Mostra saldos e status de sincronização por carteira.",
                    checked = p.showWallets,
                    onChange = { v -> saveWeb { it.copy(showWallets = v) } },
                )
                SwitchRow(
                    title = "Exibir aba Atividade",
                    sub = "Mostra histórico recente de transferências, swaps e staking.",
                    checked = p.showActivity,
                    onChange = { v -> saveWeb { it.copy(showActivity = v) } },
                )
            }

            // 6. Segurança e rede
            Group("Segurança e rede") {
                ChoiceRow(
                    title = "Duração da sessão pareada",
                    options = WebHostPrefs.SESSION_CHOICES,
                    selected = p.sessionHours,
                    label = ::sessionLabel,
                    onSelect = { v -> saveWeb { it.copy(sessionHours = v) } },
                )
                SwitchRow(
                    title = "Exigir aprovação na notificação",
                    sub = "Cada novo navegador pede confirmação no celular.",
                    checked = p.requireApproval,
                    onChange = { v -> saveWeb { it.copy(requireApproval = v) } },
                )
                SwitchRow(
                    title = "Vincular sessão ao IP",
                    sub = "Bloqueia reutilização de cookie em outro dispositivo.",
                    checked = p.bindToIp,
                    onChange = { v -> saveWeb { it.copy(bindToIp = v) } },
                )
                ChoiceRow(
                    title = "Desligar se ocioso",
                    options = WebHostPrefs.IDLE_CHOICES,
                    selected = p.autoStopMin,
                    label = ::idleLabel,
                    onSelect = { v -> saveWeb { it.copy(autoStopMin = v) } },
                )
                val ports = listOf(8787, 8080, 9090)
                ChoiceRow(
                    title = "Porta HTTP local",
                    options = ports,
                    selected = if (p.port in ports) p.port else 8787,
                    label = { it.toString() },
                    onSelect = { v -> saveWeb { it.copy(port = v) } },
                )
                SwitchRow(
                    title = "Nome local (coinportracker.local)",
                    sub = "Anuncia o endereço amigável via mDNS na rede Wi-Fi.",
                    checked = p.mdns,
                    onChange = { v -> saveWeb { it.copy(mdns = v) } },
                )
                SwitchRow(
                    title = "Permitir rede Tailscale",
                    sub = "Aceita conexões pela faixa 100.64.0.0/10.",
                    checked = p.allowTailscale,
                    onChange = { v -> saveWeb { it.copy(allowTailscale = v) } },
                )
            }

            // 7. Live preview inside app
            Group("Prévia do terminal web") {
                SwitchRow(
                    title = "Carregar prévia ao vivo",
                    sub = "Renderiza o mesmo painel do computador aqui dentro.",
                    checked = showPreview,
                    onChange = { showPreview = it },
                )
                if (showPreview) {
                    WebPreview(
                        Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .padding(vertical = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UrlCopyRow(label: String, url: String, copied: Boolean, onCopy: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(onClick = onCopy)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(url, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        if (copied) {
            Text("Copiado!", style = MaterialTheme.typography.labelMedium, color = LocalExtra.current.gain)
        } else {
            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copiar", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun webThemeLabel(t: String) = when (t) {
    "midnight" -> "Midnight"
    "aurora" -> "Aurora"
    else -> "Obsidian"
}

private fun sessionLabel(h: Int) = if (h >= 24) "${h / 24}d" else "${h}h"
private fun idleLabel(m: Int) = if (m == 0) "Nunca" else if (m >= 60) "${m / 60}h" else "${m}m"

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPreview(modifier: Modifier) {
    val ctx = LocalContext.current
    val router = remember { WebHostController.router(ctx) }
    AndroidView(
        modifier = modifier,
        factory = { c ->
            WebView(c).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest): WebResourceResponse? {
                        val u = request.url ?: return null
                        if (u.host != WebRouter.PREVIEW_HOST) return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), "".byteInputStream())
                        val qMap = u.queryParameterNames.associateWith { u.getQueryParameter(it).orEmpty() }
                        val resp = router.handle(
                            HttpRequest(request.method ?: "GET", u.encodedPath ?: "/", qMap, mapOf("host" to WebRouter.PREVIEW_HOST), ByteArray(0)),
                            "127.0.0.1",
                            preview = true,
                        )
                        val mime = resp.contentType.substringBefore(';').trim()
                        val enc = if (resp.contentType.contains("utf-8", ignoreCase = true)) "utf-8" else null
                        return WebResourceResponse(mime, enc, resp.status, "OK", resp.headers, resp.body.inputStream())
                    }
                }
                loadUrl("https://${WebRouter.PREVIEW_HOST}/")
            }
        },
    )
}
