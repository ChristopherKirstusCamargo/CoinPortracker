package com.coinportracker.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Noir Glass (14.0): vidro monocromático inspirado no Liquid Glass.
 * - [liquidGlass]: material "padrão" da camada de conteúdo (fosco, cache de GPU, sem blur por item → 120 Hz em listas).
 * - [glassBackdrop]: vidro funcional com desfoque REAL do que passa por baixo (RenderEffect via Haze, API 31+;
 *   véu translúcido nas versões anteriores), para o dock e controles flutuantes sobre mídia.
 * Ambos desenham a borda especular direcional (luz do topo-esquerda), a faixa de luz interna e o contorno escuro.
 */
enum class GlassTier { HERO, CARD, INNER, PILL }

/** Estado de captura do conteúdo atrás do vidro (fornecido pela raiz do app; nulo em prévias/testes simples). */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/** Altura reservada pelo dock flutuante: as telas de aba somam isso ao fim da rolagem. */
val LocalDockInset = staticCompositionLocalOf { 0.dp }

private fun CacheDrawScope.rim(shape: Shape, dark: Boolean, strength: Float, x: ExtraColors): DrawScope.() -> Unit {
    val outline = shape.createOutline(size, layoutDirection, this)
    val w = 1.dp.toPx()
    // luz direcional: forte no topo-esquerda, quase nada na base-direita (lente que concentra luz na borda)
    val spec = Brush.linearGradient(
        0f to Color.White.copy(alpha = (if (dark) 0.42f else 0.95f) * strength),
        0.35f to Color.White.copy(alpha = (if (dark) 0.10f else 0.55f) * strength),
        0.7f to Color.White.copy(alpha = (if (dark) 0.04f else 0.25f) * strength),
        1f to Color.White.copy(alpha = (if (dark) 0.16f else 0.4f) * strength),
        start = Offset.Zero, end = Offset(size.width, size.height),
    )
    val outer = if (dark) Color.Black.copy(alpha = 0.55f) else x.glassBorderBottom
    val band = Brush.verticalGradient(
        0f to Color.White.copy(alpha = (if (dark) 0.10f else 0.5f) * strength),
        0.12f to Color.Transparent, 0.9f to Color.Transparent,
        1f to Color.White.copy(alpha = (if (dark) 0.035f else 0.2f) * strength),
    )
    val specStroke = Stroke(w); val outerStroke = Stroke(0.7.dp.toPx())
    return {
        drawRect(band)
        when (outline) {
            is Outline.Rounded -> {
                val cr = CornerRadius(outline.roundRect.topLeftCornerRadius.x, outline.roundRect.topLeftCornerRadius.y)
                drawRoundRect(outer, cornerRadius = cr, style = outerStroke)
                drawRoundRect(spec, topLeft = Offset(w / 2, w / 2), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius((cr.x - w / 2).coerceAtLeast(0f), (cr.y - w / 2).coerceAtLeast(0f)), style = specStroke)
            }
            else -> { drawOutline(outline, outer, style = outerStroke); drawOutline(outline, spec, style = specStroke) }
        }
    }
}

@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(28.dp),
    tier: GlassTier = GlassTier.CARD,
    @Suppress("UNUSED_PARAMETER") accentTint: Color = Color.Unspecified,
): Modifier {
    val x = LocalExtra.current
    val dark = x.isDark
    val (top, bottom) = when (tier) {
        GlassTier.INNER -> x.innerCard to x.innerCard.copy(alpha = if (dark) 0.70f else 0.9f)
        GlassTier.PILL -> (if (dark) Color(0x24FFFFFF) else Color(0xE6FFFFFF)) to (if (dark) Color(0x0FFFFFFF) else Color(0xCCF6F6F7))
        GlassTier.HERO -> x.glassFillTop to x.glassFillBottom
        GlassTier.CARD -> x.glassFillTop to x.glassFillBottom
    }
    val strength = when (tier) { GlassTier.HERO, GlassTier.PILL -> 1f; GlassTier.CARD -> 0.8f; GlassTier.INNER -> 0.5f }
    val elev: Dp = when (tier) { GlassTier.HERO -> if (dark) 18.dp else 10.dp; GlassTier.PILL -> if (dark) 8.dp else 4.dp; else -> 0.dp }
    val shadowMod = if (elev > 0.dp) Modifier.shadow(elev, shape, ambientColor = Color.Black.copy(alpha = if (dark) 0.6f else 0.12f),
        spotColor = Color.Black.copy(alpha = if (dark) 0.45f else 0.08f)) else Modifier
    return this.then(shadowMod).clip(shape).drawWithCache {
        val fill = Brush.verticalGradient(listOf(top, bottom))
        val sheen = Brush.radialGradient(listOf(Color.White.copy(alpha = if (dark) 0.06f * strength else 0.3f * strength), Color.Transparent),
            center = Offset(size.width * 0.18f, 0f), radius = (size.maxDimension * 0.9f).coerceAtLeast(1f))
        val drawRim = rim(shape, dark, strength, x)
        onDrawWithContent {
            drawRect(fill); drawRect(sheen)
            drawContent()
            drawRim()
        }
    }
}

/**
 * Vidro com desfoque real do conteúdo atrás ([LocalHaze]). [clear] = variante transparente para mídia (GIF/foto),
 * com véu escuro de ~35% para manter o texto legível.
 */
@Composable
fun Modifier.glassBackdrop(shape: Shape, clear: Boolean = false, elevation: Dp = 0.dp): Modifier {
    val st = LocalHaze.current ?: return liquidGlass(shape, GlassTier.PILL)
    val x = LocalExtra.current
    val dark = x.isDark
    val bg = MaterialTheme.colorScheme.background
    val style = remember(dark, clear, bg) {
        val tint = when {
            clear -> Color.Black.copy(alpha = 0.35f)
            dark -> bg.copy(alpha = 0.55f)
            else -> Color.White.copy(alpha = 0.62f)
        }
        HazeStyle(
            backgroundColor = bg,
            tints = listOf(HazeTint(tint)),
            blurRadius = if (clear) 16.dp else 26.dp,
            noiseFactor = 0.04f,
            fallbackTint = HazeTint(if (dark) bg.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f)),
        )
    }
    val shadowMod = if (elevation > 0.dp) Modifier.shadow(elevation, shape, ambientColor = Color.Black.copy(alpha = if (dark) 0.6f else 0.14f),
        spotColor = Color.Black.copy(alpha = if (dark) 0.45f else 0.08f)) else Modifier
    return this.then(shadowMod).clip(shape)
        .drawWithCache { val r = rim(shape, dark, 1f, x); onDrawWithContent { drawContent(); r() } }
        .hazeEffect(st, style)
}

/** Aura atmosférica monocromática atrás dos cabeçalhos principais (luz branca difusa, sem cor). */
@Composable
fun AmbientAura(
    color: Color,
    modifier: Modifier = Modifier,
    intensity: Float = 0.20f,
) {
    val x = LocalExtra.current
    // 14.0: a aura é sempre neutra; [color] só modula a intensidade (lucro/prejuízo não tingem o fundo)
    val neutral = if (x.isDark) Color.White else Color.Black
    val animColor by animateColorAsState(neutral, tween(Motion.d(450)), label = "aura")
    val peak = (if (x.isDark) intensity * 0.45f else intensity * 0.18f) * (if (color == Color.Unspecified) 1f else 1f)
    Canvas(modifier) {
        val r = size.maxDimension * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(animColor.copy(alpha = peak), animColor.copy(alpha = peak * 0.3f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.2f),
                radius = r.coerceAtLeast(1f),
            ),
            radius = r,
            center = Offset(size.width * 0.5f, size.height * 0.2f),
        )
    }
}

/** Grupo em vidro recuado (estilo iOS/One UI) para listas: material fosco com hairlines internas. */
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
            .liquidGlass(RoundedCornerShape(26.dp), GlassTier.CARD, accentTint)
            .padding(horizontal = paddingHorizontal, vertical = paddingVertical),
        content = content,
    )
}
