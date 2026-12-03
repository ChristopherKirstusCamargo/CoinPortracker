package com.coinportracker.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Camadas de vidro líquido (iOS Liquid Glass × One UI 8 × M3 Expressive), com cache de GPU para 120 Hz. */
enum class GlassTier { HERO, CARD, INNER, PILL }

@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(26.dp),
    tier: GlassTier = GlassTier.CARD,
    accentTint: Color = Color.Unspecified,
): Modifier {
    val x = LocalExtra.current
    val dark = x.isDark
    val hasTint = accentTint != Color.Unspecified
    val tintAlpha = when (tier) {
        GlassTier.HERO -> if (dark) 0.14f else 0.08f
        GlassTier.CARD -> if (dark) 0.10f else 0.06f
        GlassTier.INNER -> if (dark) 0.11f else 0.07f
        GlassTier.PILL -> if (dark) 0.16f else 0.10f
    }
    val topBase = when (tier) {
        GlassTier.INNER -> x.innerCard
        GlassTier.PILL -> if (dark) x.cardHigh.copy(alpha = 0.92f) else x.glassFillTop
        else -> x.glassFillTop
    }
    val bottomBase = when (tier) {
        GlassTier.INNER -> x.innerCard.copy(alpha = if (dark) 0.72f else 0.88f)
        GlassTier.PILL -> x.glassFillBottom
        else -> x.glassFillBottom
    }
    val fillTop = if (hasTint) accentTint.copy(alpha = tintAlpha).compositeOver(topBase) else topBase
    val fillBottom = if (hasTint) accentTint.copy(alpha = tintAlpha * 0.45f).compositeOver(bottomBase) else bottomBase

    val borderTop = if (hasTint && dark) accentTint.copy(alpha = 0.34f).compositeOver(x.glassBorderTop) else x.glassBorderTop
    val borderBottom = if (hasTint && !dark) accentTint.copy(alpha = 0.22f) else x.glassBorderBottom
    val borderW: Dp = when (tier) {
        GlassTier.HERO, GlassTier.PILL -> 1.dp
        GlassTier.CARD -> 0.9.dp
        GlassTier.INNER -> 0.75.dp
    }
    val elev: Dp = when (tier) {
        GlassTier.HERO -> if (dark) 14.dp else 8.dp
        GlassTier.PILL -> if (dark) 6.dp else 3.dp
        GlassTier.CARD, GlassTier.INNER -> 0.dp
    }
    val sheenAlpha = when (tier) {
        GlassTier.HERO -> if (dark) 0.11f else 0.55f
        GlassTier.CARD -> if (dark) 0.07f else 0.40f
        GlassTier.PILL -> if (dark) 0.10f else 0.50f
        GlassTier.INNER -> if (dark) 0.04f else 0.25f
    }
    val shadowMod = if (elev > 0.dp) {
        Modifier.shadow(
            elevation = elev,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (dark) 0.50f else 0.10f),
            spotColor = Color.Black.copy(alpha = if (dark) 0.38f else 0.07f),
        )
    } else Modifier

    return this
        .then(shadowMod)
        .clip(shape)
        .drawWithCache {
            val fillBrush = Brush.verticalGradient(listOf(fillTop, fillBottom))
            val sheenBrush = Brush.verticalGradient(
                listOf(x.glassHighlight.copy(alpha = sheenAlpha), Color.Transparent),
                endY = size.height * 0.44f,
            )
            val borderBrush = Brush.linearGradient(listOf(borderTop, borderBottom))
            val stroke = Stroke(borderW.toPx())
            val outline = shape.createOutline(size, layoutDirection, this)
            onDrawBehind {
                drawRect(fillBrush)
                drawRect(sheenBrush)
                when (outline) {
                    is Outline.Rounded -> drawRoundRect(
                        borderBrush,
                        cornerRadius = CornerRadius(outline.roundRect.topLeftCornerRadius.x, outline.roundRect.topLeftCornerRadius.y),
                        style = stroke,
                    )
                    else -> drawOutline(outline, borderBrush, style = stroke)
                }
            }
        }
}

/** Aura atmosférica sutil atrás dos cabeçalhos principais (sempre ativa). */
@Composable
fun AmbientAura(
    color: Color,
    modifier: Modifier = Modifier,
    intensity: Float = 0.20f,
) {
    val x = LocalExtra.current
    val animColor by animateColorAsState(color, tween(Motion.d(450)), label = "aura")
    val peak = if (x.isDark) intensity else intensity * 0.60f
    Canvas(modifier) {
        val r = size.maxDimension * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(animColor.copy(alpha = peak), animColor.copy(alpha = peak * 0.35f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.26f),
                radius = r.coerceAtLeast(1f),
            ),
            radius = r,
            center = Offset(size.width * 0.5f, size.height * 0.26f),
        )
    }
}

/** Grupo em vidro recuado (estilo One UI 8 / iOS) para listas de ativos e linhas. */
@Composable
fun InsetGlassGroup(
    modifier: Modifier = Modifier,
    paddingVertical: Dp = 6.dp,
    paddingHorizontal: Dp = 6.dp,
    accentTint: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(24.dp), GlassTier.CARD, accentTint)
            .padding(horizontal = paddingHorizontal, vertical = paddingVertical),
        content = content,
    )
}
