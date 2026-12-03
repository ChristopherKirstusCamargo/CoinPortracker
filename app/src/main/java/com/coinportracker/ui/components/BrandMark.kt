package com.coinportracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Marca geométrica CoinPortracker — anel orbital aberto + onda ascendente com gradiente ciano/índigo.
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28)
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF131B33), Color(0xFF0B0E1A), Color(0xFF070912))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.30f
            val ringStroke = minOf(w, h) * 0.085f

            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to Color(0xFF4DF2D8),
                    0.45f to Color(0xFF60A5FA),
                    0.85f to Color(0xFF8B5CF6),
                    1.0f to Color(0xFF4DF2D8),
                ),
                startAngle = 22f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = ringStroke, cap = StrokeCap.Round),
            )

            val p = Path().apply {
                moveTo(cx - r * 0.50f, cy + r * 0.20f)
                cubicTo(
                    cx - r * 0.20f, cy + r * 0.20f,
                    cx - r * 0.15f, cy - r * 0.22f,
                    cx + r * 0.02f, cy - r * 0.18f,
                )
                cubicTo(
                    cx + r * 0.15f, cy - r * 0.14f,
                    cx + r * 0.18f, cy + r * 0.08f,
                    cx + r * 0.54f, cy - r * 0.34f,
                )
            }
            drawPath(
                path = p,
                brush = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF4DF2D8))),
                style = Stroke(width = ringStroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawCircle(
                color = Color(0xFF4DF2D8),
                radius = ringStroke * 0.58f,
                center = Offset(cx + r * 0.54f, cy - r * 0.34f),
            )
        }
    }
}
