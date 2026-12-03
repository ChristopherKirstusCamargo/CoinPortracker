package com.coinportracker.share

import android.content.Context
import android.graphics.*
import androidx.core.content.res.ResourcesCompat
import com.coinportracker.R
import com.coinportracker.data.HubState
import kotlin.math.roundToInt

/** Uma posição no cartão (só percentual; valor em USD só se o usuário ligar "Mostrar valores"). */
data class ShareSlice(val label: String, val share: Double)

data class ShareData(
    val positions: List<ShareSlice>,
    val chains: List<ShareSlice>,
    val assetCount: Int,
    val chainCount: Int,
    val totalText: String?,
    val dateText: String,
) {
    companion object {
        /** Monta os dados a partir do portfólio. Agrupa o que passar do top N em "Outros". */
        fun from(h: HubState, topN: Int, totalText: String?, dateText: String): ShareData {
            val total = h.agg.totalUsd.takeIf { it > 0 } ?: 1.0
            // agrupa pelo símbolo (SOL em stake + SOL livre = SOL)
            val bySym = h.agg.assets.filter { it.valueUsd > 0 }.groupBy { it.symbol.uppercase() }
                .map { (_, l) -> l.maxBy { it.valueUsd }.symbol to l.sumOf { it.valueUsd } }.sortedByDescending { it.second }
            val sorted = bySym
            val top = sorted.take(topN).map { ShareSlice(it.first, it.second / total) }
            val rest = sorted.drop(topN).sumOf { it.second } / total
            val chains = h.agg.byNetwork.filter { it.share > 0 }.sortedByDescending { it.share }.map { ShareSlice(it.label, it.share) }
            return ShareData(if (rest > 0.0005) top + ShareSlice("Outros", rest) else top, chains, sorted.size, chains.size, totalText, dateText)
        }
    }
}

/** BANNER = mídia do banner do Início; GALLERY = qualquer foto ou GIF escolhido no aparelho. */
enum class ShareBg(val label: String) { BANNER("Banner"), GALLERY("Galeria"), SOLID("Sólido"), GRADIENT("Degradê") }
enum class ShareStyle(val label: String) { DONUT("Rosca"), BARS("Barras") }

data class ShareOptions(
    val style: ShareStyle = ShareStyle.DONUT,
    val topN: Int = 5,
    val showChains: Boolean = true,
    val showCount: Boolean = true,
    val showDate: Boolean = true,
    val showValues: Boolean = false,
    val bg: ShareBg = ShareBg.BANNER,
    /** 15.0: modo discreto — esconde também os percentuais (só a forma da alocação aparece). */
    val hidePercents: Boolean = false,
)

/**
 * Desenha o cartão de compartilhar (1080×1350 por padrão, proporção 4:5) com Canvas do Android:
 * monocromático, logo "C", alocação em rosca ou barras, top posições com %, redes. Sem valores
 * monetários a menos que o usuário ligue "Mostrar valores". Gerado fora da tela (funciona com
 * a proteção de captura ligada).
 */
class ShareCardRenderer(ctx: Context) {
    private val semibold = runCatching { ResourcesCompat.getFont(ctx, R.font.inter_semibold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    private val bold = runCatching { ResourcesCompat.getFont(ctx, R.font.inter_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    private val medium = runCatching { ResourcesCompat.getFont(ctx, R.font.inter_medium) }.getOrNull() ?: Typeface.DEFAULT
    private val display = runCatching { ResourcesCompat.getFont(ctx, R.font.inter_display_semibold) }.getOrNull() ?: bold
    private val logo: Bitmap? = runCatching { BitmapFactory.decodeResource(ctx.resources, R.drawable.splash_mark) }.getOrNull()

    fun render(w: Int, h: Int, d: ShareData, o: ShareOptions, bg: Bitmap?): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(b), w, h, d, o, bg)
        return b
    }

    /** Só o degradê + interface, fundo transparente — para sobrepor um vídeo no export MP4. */
    fun foreground(w: Int, h: Int, d: ShareData, o: ShareOptions): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(b), w, h, d, o, bg = null, paintBackground = false, dimOverVideo = true)
        return b
    }

    fun draw(c: Canvas, w: Int, h: Int, d: ShareData, o: ShareOptions, bg: Bitmap?) =
        draw(c, w, h, d, o, bg, paintBackground = true, dimOverVideo = false)

    fun draw(c: Canvas, w: Int, h: Int, d: ShareData, o: ShareOptions, bg: Bitmap?, paintBackground: Boolean, dimOverVideo: Boolean) {
        val s = w / 1080f
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        // fundo
        when {
            dimOverVideo -> {
                p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(0x8C000000.toInt(), 0xB3000000.toInt(), 0xE6000000.toInt()), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
            }
            paintBackground && bg != null && (o.bg == ShareBg.BANNER || o.bg == ShareBg.GALLERY) -> {
                c.drawColor(Color.BLACK)
                val sc = maxOf(w / bg.width.toFloat(), h / bg.height.toFloat())
                val dw = bg.width * sc; val dh = bg.height * sc
                c.drawBitmap(bg, null, RectF((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2), p)
                p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(0x8C000000.toInt(), 0xB3000000.toInt(), 0xE6000000.toInt()), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
            }
            paintBackground && o.bg == ShareBg.GRADIENT -> {
                p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), intArrayOf(0xFF2A2A2A.toInt(), 0xFF101010.toInt(), 0xFF000000.toInt()), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
                p.shader = RadialGradient(w * 0.85f, h * 0.1f, w * 0.7f, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
            }
            paintBackground -> c.drawColor(0xFF0B0B0B.toInt())
        }
        // 15.0 Noir Glass: painel de vidro com borda de luz, tipografia Inter Display, rosca com cantos arredondados
        val pad = 72f * s
        val white = Color.WHITE; val mid = 0xFFB4B4BA.toInt(); val low = 0xFF7A7A82.toInt()
        fun text(t: String, x: Float, y: Float, size: Float, tf: Typeface, color: Int, align: Paint.Align = Paint.Align.LEFT, track: Float = 0f) {
            p.typeface = tf; p.textSize = size * s; p.color = color; p.textAlign = align; p.shader = null; p.style = Paint.Style.FILL
            p.letterSpacing = track
            c.drawText(t, x, y, p)
            p.letterSpacing = 0f
        }
        fun pc(v: Double) = if (o.hidePercents) "•••" else pct(v)
        // painel de vidro
        val panel = RectF(pad * 0.55f, pad * 0.55f, w - pad * 0.55f, h - pad * 0.55f)
        val rr = 56f * s
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, panel.top, 0f, panel.bottom, intArrayOf(0x1FFFFFFF, 0x0DFFFFFF, 0x14FFFFFF), null, Shader.TileMode.CLAMP)
        c.drawRoundRect(panel, rr, rr, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f * s
        p.shader = LinearGradient(panel.left, panel.top, panel.right, panel.bottom, intArrayOf(0x73FFFFFF, 0x14FFFFFF, 0x0AFFFFFF, 0x40FFFFFF), null, Shader.TileMode.CLAMP)
        c.drawRoundRect(panel, rr, rr, p); p.shader = null; p.style = Paint.Style.FILL
        // brilho no topo do vidro
        p.shader = RadialGradient(panel.left + panel.width() * 0.25f, panel.top, panel.width() * 0.6f, 0x1AFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawRoundRect(panel, rr, rr, p); p.shader = null
        val left = panel.left + 64f * s; val right = panel.right - 64f * s
        // topo: selo do app + marca + data
        val badge = RectF(left, panel.top + 60f * s, left + 88f * s, panel.top + 148f * s)
        p.color = 0xFF000000.toInt(); c.drawRoundRect(badge, 26f * s, 26f * s, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2f * s; p.color = 0x40FFFFFF; c.drawRoundRect(badge, 26f * s, 26f * s, p); p.style = Paint.Style.FILL
        logo?.let { val i = 14f * s; c.drawBitmap(it, null, RectF(badge.left + i, badge.top + i, badge.right - i, badge.bottom - i), p) }
        text("CoinPortracker", badge.right + 26f * s, badge.centerY() - 4f * s, 38f, semibold, white)
        text("PORTFÓLIO", badge.right + 26f * s, badge.centerY() + 36f * s, 22f, medium, low, track = 0.18f)
        if (o.showDate) text(d.dateText, right, badge.centerY() + 10f * s, 28f, medium, mid, Paint.Align.RIGHT)
        // título + total
        var y = badge.bottom + 120f * s
        if (o.showValues && d.totalText != null && !o.hidePercents) {
            text("Patrimônio", left, y - 52f * s, 30f, medium, mid)
            text(d.totalText, left, y + 30f * s, 92f, display, white)
            y += 30f * s
        } else text("Minha alocação", left, y, 76f, display, white)
        y += 58f * s
        val sub = buildList {
            if (o.showCount) add(if (d.assetCount == 1) "1 ativo" else "${d.assetCount} ativos")
            if (o.showCount && d.chainCount > 0) add(if (d.chainCount == 1) "1 rede" else "${d.chainCount} redes")
        }
        if (sub.isNotEmpty()) text(sub.joinToString("  ·  "), left, y, 30f, medium, mid)
        y += 64f * s
        // linha de luz
        p.shader = LinearGradient(left, 0f, right, 0f, intArrayOf(0x00FFFFFF, 0x40FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        c.drawRect(left, y, right, y + 1.6f * s, p); p.shader = null
        y += 56f * s
        val shades = intArrayOf(0xFFFFFFFF.toInt(), 0xFFCFCFD4.toInt(), 0xFFA2A2A8.toInt(), 0xFF7C7C84.toInt(), 0xFF5C5C64.toInt(), 0xFF46464D.toInt(), 0xFF38383E.toInt(), 0xFF2D2D33.toInt(), 0xFF25252A.toInt())
        val items = d.positions
        if (o.style == ShareStyle.DONUT) {
            val dia = 400f * s
            val cx = left + dia / 2; val cy = y + dia / 2
            val sw = 50f * s
            val rect = RectF(cx - dia / 2 + sw / 2, cy - dia / 2 + sw / 2, cx + dia / 2 - sw / 2, cy + dia / 2 - sw / 2)
            p.style = Paint.Style.STROKE; p.strokeWidth = sw; p.strokeCap = Paint.Cap.BUTT
            p.color = 0x1AFFFFFF; c.drawArc(rect, 0f, 360f, false, p)
            p.strokeCap = Paint.Cap.ROUND
            val capDeg = Math.toDegrees((sw / 2 / (rect.width() / 2)).toDouble()).toFloat()
            var start = -90f
            items.forEachIndexed { i, it ->
                val sweep = (it.share * 360).toFloat()
                val drawSweep = sweep - 2 * capDeg - 3f
                p.color = shades[i.coerceAtMost(shades.size - 1)]
                if (drawSweep > 0.5f) c.drawArc(rect, start + capDeg + 1.5f, drawSweep, false, p)
                else if (sweep > 0.8f) c.drawPoint(rect.centerX() + rect.width() / 2 * Math.cos(Math.toRadians((start + sweep / 2).toDouble())).toFloat(), rect.centerY() + rect.height() / 2 * Math.sin(Math.toRadians((start + sweep / 2).toDouble())).toFloat(), p)
                start += sweep
            }
            p.strokeCap = Paint.Cap.BUTT; p.style = Paint.Style.FILL
            items.firstOrNull()?.let { top ->
                text(pc(top.share), cx, cy + 10 * s, 64f, display, white, Paint.Align.CENTER)
                text(top.label.take(10), cx, cy + 56 * s, 26f, medium, mid, Paint.Align.CENTER)
            }
            // legenda à direita, com divisórias finas
            val lx = left + dia + 64 * s
            val rowH = minOf(76f * s, dia / items.size.coerceAtLeast(1))
            var ly = cy - rowH * items.size / 2 + rowH * 0.62f
            items.forEachIndexed { i, it ->
                p.color = shades[i.coerceAtMost(shades.size - 1)]
                c.drawCircle(lx + 10 * s, ly - 11 * s, 10 * s, p)
                text(ellipsize(it.label, 9), lx + 36 * s, ly - 1 * s, 34f, semibold, white)
                text(pc(it.share), right, ly - 1 * s, 34f, semibold, mid, Paint.Align.RIGHT)
                if (i < items.lastIndex) { p.color = 0x14FFFFFF; c.drawRect(lx, ly + rowH * 0.38f - s, right, ly + rowH * 0.38f, p) }
                ly += rowH
            }
            y += dia + 72 * s
        } else {
            items.forEachIndexed { i, it ->
                text(ellipsize(it.label, 14), left, y, 34f, semibold, white)
                text(pc(it.share), right, y, 34f, semibold, mid, Paint.Align.RIGHT)
                y += 24 * s
                p.color = 0x1AFFFFFF; c.drawRoundRect(RectF(left, y, right, y + 14 * s), 7 * s, 7 * s, p)
                p.color = shades[i.coerceAtMost(shades.size - 1)]
                c.drawRoundRect(RectF(left, y, left + ((right - left) * it.share.toFloat()).coerceAtLeast(14 * s), y + 14 * s), 7 * s, 7 * s, p)
                y += 64 * s
            }
            y += 16 * s
        }
        // redes em pílulas de vidro
        if (o.showChains && d.chains.isNotEmpty() && y < panel.bottom - 200 * s) {
            text("REDES", left, y, 22f, medium, low, track = 0.18f)
            y += 26 * s
            var x = left
            for (ch in d.chains.take(5)) {
                val label = if (o.hidePercents) ch.label else "${ch.label}  ${pct(ch.share)}"
                p.typeface = semibold; p.textSize = 28f * s
                val tw = p.measureText(label) + 48 * s
                if (x + tw > right) break
                val pill = RectF(x, y, x + tw, y + 60 * s)
                p.color = 0x17FFFFFF; c.drawRoundRect(pill, 30 * s, 30 * s, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * s; p.color = 0x26FFFFFF; c.drawRoundRect(pill, 30 * s, 30 * s, p); p.style = Paint.Style.FILL
                text(label, x + 24 * s, y + 40 * s, 28f, semibold, white)
                x += tw + 14 * s
            }
        }
        // rodapé
        text("Somente leitura · sem chaves privadas", left, panel.bottom - 56f * s, 24f, medium, low)
    }

    companion object {
        const val W = 1080
        const val H = 1350
        /** PNG exportado em 2× (2160×2700) para ficar nítido em telas densas e ao ampliar. */
        const val EXPORT_SCALE = 2
        fun pct(v: Double): String {
            val x = v * 100
            return if (x >= 10 || x == 0.0) "${x.roundToInt()}%" else String.format(java.util.Locale("pt", "BR"), "%.1f%%", x)
        }
        private fun ellipsize(s: String, n: Int) = if (s.length <= n) s else s.take(n - 1) + "…"
    }
}
