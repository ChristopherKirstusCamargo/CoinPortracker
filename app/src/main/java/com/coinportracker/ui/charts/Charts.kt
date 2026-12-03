package com.coinportracker.ui.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.coinportracker.ui.theme.LocalExtra
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Minigráfico estático (sem toque) usado nas listas de mercado. */
@Composable
fun Sparkline(values: List<Double>, color: Color, modifier: Modifier = Modifier) {
    if (values.size < 2) { Box(modifier); return }
    // 168 pontos (7 d por hora) em ~50 dp viram uma faixa serrilhada; médias por blocos (até 48 pontos) mantêm a forma
    val pts = remember(values) { sparkDownsample(values, 48) }
    Box(modifier.drawWithCache {
        val values = pts
        var lo = Double.MAX_VALUE; var hi = -Double.MAX_VALUE
        for (v in values) { if (v < lo) lo = v; if (v > hi) hi = v }
        val (l, r) = com.coinportracker.ui.components.sparkRange(lo, hi)
        val inset = size.height * 0.06f; val h = size.height - 2 * inset
        val p = Path()
        values.forEachIndexed { i, v -> val x = i / (values.size - 1f) * size.width; val y = (inset + h - (v - l) / r * h).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
        val stroke = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        onDrawBehind { drawPath(p, color, style = stroke) }
    })
}

/** Médias por blocos para no máximo [max] pontos (mantém primeiro e último valor exatos). */
internal fun sparkDownsample(v: List<Double>, max: Int): List<Double> {
    if (v.size <= max || max < 3) return v
    val out = ArrayList<Double>(max)
    out += v.first()
    val inner = max - 2
    val step = (v.size - 2).toDouble() / inner
    for (b in 0 until inner) {
        val from = 1 + (b * step).toInt(); val to = (1 + ((b + 1) * step).toInt()).coerceAtMost(v.size - 1).coerceAtLeast(from + 1)
        var s = 0.0; for (i in from until to) s += v[i]; out += s / (to - from)
    }
    out += v.last()
    return out
}
