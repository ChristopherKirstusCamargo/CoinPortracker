package com.coinportracker.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.MutableIntState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

/** Conversão do toque (x em pixels) para o ponto mais próximo da série — pura, testável. */
object ChartScrubMath {
    /** Posição horizontal 0..1 dentro da área desenhada (descontando a margem lateral). */
    fun fraction(x: Float, width: Float, padX: Float): Float {
        val w = width - 2 * padX
        if (w <= 0f) return 0f
        return ((x - padX) / w).coerceIn(0f, 1f)
    }

    /** Índice do ponto com x mais próximo de [f] (fx em ordem crescente; busca binária, sem alocação). */
    fun nearest(fx: FloatArray, f: Float): Int {
        val n = fx.size
        if (n <= 1) return 0
        if (f <= fx[0]) return 0
        if (f >= fx[n - 1]) return n - 1
        var lo = 0; var hi = n - 1
        while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (fx[m] <= f) lo = m else hi = m }
        return if (f - fx[lo] <= fx[hi] - f) lo else hi
    }

    /** Pontos igualmente espaçados (gráficos desenhados por índice). */
    fun uniform(n: Int): FloatArray = FloatArray(n) { if (n <= 1) 0f else it / (n - 1f) }

    fun index(x: Float, width: Float, padX: Float, fx: FloatArray): Int = nearest(fx, fraction(x, width, padX))
}

enum class ScrubPhase { PENDING, SCRUB, SCROLL }

/**
 * Decide, a partir do deslocamento desde o toque, se o gesto é inspeção do gráfico ou rolagem da página.
 * Horizontal entra com um limiar bem menor que o da rolagem (resposta imediata); vertical continua rolando a tela;
 * dedo parado por [holdMs] também inspeciona (sem esperar o toque longo do sistema).
 */
class ScrubDecider(private val hSlop: Float, private val vSlop: Float, val holdMs: Long = HOLD_MS) {
    fun decide(dx: Float, dy: Float, elapsedMs: Long): ScrubPhase {
        val ax = abs(dx); val ay = abs(dy)
        if (ax >= hSlop && ax >= ay * 0.75f) return ScrubPhase.SCRUB
        if (ay >= vSlop && ay > ax) return ScrubPhase.SCROLL
        if (ay >= hSlop && ay > ax * 1.5f) return if (elapsedMs < holdMs) ScrubPhase.PENDING else ScrubPhase.SCROLL
        if (elapsedMs >= holdMs) return ScrubPhase.SCRUB
        return ScrubPhase.PENDING
    }

    companion object {
        const val HOLD_MS = 90L
        /** Fração do touch slop do sistema usada para o arraste horizontal. */
        const val H_SLOP_FACTOR = 0.35f
    }
}

/**
 * Inspeção por toque compartilhada por todos os gráficos de linha.
 * Escreve só em [scrub] (lido na fase de desenho: nada recompõe por quadro) e avisa [onScrub] apenas quando o ponto
 * muda. Vibração leve ao trocar de ponto, limitada a uma a cada 30 ms em séries densas.
 */
fun Modifier.chartScrub(
    fx: FloatArray,
    padX: Dp,
    scrub: MutableIntState,
    haptic: HapticFeedback?,
    onScrub: (Int?) -> Unit,
): Modifier = pointerInput(fx) {
    if (fx.size < 2) return@pointerInput
    val slop = viewConfiguration.touchSlop
    val decider = ScrubDecider(slop * ScrubDecider.H_SLOP_FACTOR, slop)
    val pad = padX.toPx()
    var lastTick = 0L
    fun select(x: Float, t: Long) {
        val i = ChartScrubMath.index(x, size.width.toFloat(), pad, fx)
        if (i == scrub.intValue) return
        scrub.intValue = i
        onScrub(i)
        if (haptic != null && com.coinportracker.ui.theme.Motion.haptics && t - lastTick >= 30) {
            lastTick = t; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val id = down.id
        val t0 = down.uptimeMillis
        var lastT = t0
        var x = down.position.x
        var dx = 0f; var dy = 0f
        var phase = ScrubPhase.PENDING
        while (phase == ScrubPhase.PENDING) {
            val remaining = (decider.holdMs - (lastT - t0)).coerceAtLeast(1)
            val ev: PointerEvent? = withTimeoutOrNull(remaining) { awaitPointerEvent() }
            if (ev == null) { phase = decider.decide(dx, dy, decider.holdMs); break }
            if (ev.changes.count { it.pressed } > 1) return@awaitEachGesture // dois dedos: não é inspeção
            val ch = ev.changes.firstOrNull { it.id == id } ?: return@awaitEachGesture
            if (!ch.pressed || ch.isConsumed) return@awaitEachGesture // toque simples ou a lista já rolou
            lastT = ch.uptimeMillis; x = ch.position.x
            dx = ch.position.x - down.position.x; dy = ch.position.y - down.position.y
            phase = decider.decide(dx, dy, lastT - t0)
            if (phase == ScrubPhase.SCRUB) ch.consume()
        }
        if (phase != ScrubPhase.SCRUB) return@awaitEachGesture
        try {
            select(x, lastT)
            while (true) {
                val ev = awaitPointerEvent()
                val ch = ev.changes.firstOrNull { it.id == id } ?: break
                if (!ch.pressed) break
                ch.consume()
                select(ch.position.x, ch.uptimeMillis)
            }
        } finally {
            if (scrub.intValue != -1) { scrub.intValue = -1; onScrub(null) }
        }
    }
}
