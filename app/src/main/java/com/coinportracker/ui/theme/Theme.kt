package com.coinportracker.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coinportracker.R
import com.coinportracker.settings.ThemeMode

/**
 * Identidade "Noir Glass" (14.0): preto e branco, sóbria e minimalista. Vidro monocromático com borda especular,
 * acento branco (preto no tema claro) e cor apenas para lucro/prejuízo. Os nomes antigos (Cyan, Indigo, Violet…)
 * continuam existindo como aliases neutros para não quebrar referências.
 */
object Palette {
    val Black = Color(0xFF000000)
    val Ink = Color(0xFF0A0A0B)
    val Navy900 = Color(0xFF0A0A0B)
    val Navy800 = Color(0xFF141416)
    val Navy700 = Color(0xFF1C1C1F)
    val Navy600 = Color(0xFF26262A)
    val Graphite = Color(0xFF2A2B2E)
    val Electric = Color(0xFFF5F5F7)
    val ElectricSoft = Color(0xFFD9D9DE)
    val Violet = Color(0xFFE6E6EA)
    val VioletDeep = Color(0xFF1E1E21)
    val Cyan = Color(0xFFFFFFFF)
    val Indigo = Color(0xFF0A0A0B)
    val IndigoDeep = Color(0xFF1A1A1C)
    val Rose = Color(0xFFF2555A)
    val TextHi = Color(0xFFF5F5F7)
    val TextMid = Color(0xFFA1A1A6)
    val TextLow = Color(0xFF8A8A90)
    val Hairline = Color(0xFF2A2B2E)
    val Gain = Color(0xFF34C77B)
    val Loss = Color(0xFFF2555A)
    val Warn = Color(0xFFE0B25C)
    /** Escala de cinzas para alocação (vizinhos sempre com luminância bem diferente). */
    val chart = listOf(
        Color(0xFFFFFFFF), Color(0xFF8E8E93), Color(0xFFD1D1D6), Color(0xFF5E5E63), Color(0xFFB0B0B5),
        Color(0xFF46464A), Color(0xFFE8E8EC), Color(0xFF737378), Color(0xFFC2C2C7), Color(0xFF38383B),
    )
    val chartLight = listOf(
        Color(0xFF0A0A0B), Color(0xFF7C7C82), Color(0xFF3A3A3E), Color(0xFFA5A5AA), Color(0xFF26262A),
        Color(0xFF8E8E93), Color(0xFF4E4E53), Color(0xFFB8B8BD), Color(0xFF636368), Color(0xFF1A1A1C),
    )
}

@Immutable
data class ExtraColors(
    val gain: Color, val loss: Color, val warn: Color, val cardBorder: Color, val cardTop: Color, val cardBottom: Color,
    val accentGlow: Color, val subtle: Color, val card: Color = cardTop, val cardHigh: Color = cardTop, val onAccent: Color = Color.Black,
    val isDark: Boolean = true, val shimmer: Color = Color(0x14FFFFFF), val divider: Color = Color(0x0FFFFFFF),
    val glassFillTop: Color = cardTop,
    val glassFillBottom: Color = cardBottom,
    val glassBorderTop: Color = Color(0x28FFFFFF),
    val glassBorderBottom: Color = Color(0x0AFFFFFF),
    val glassHighlight: Color = Color(0x14FFFFFF),
    val accent: Color = Palette.Electric,
    val innerCard: Color = cardHigh,
)

val LocalExtra = staticCompositionLocalOf {
    ExtraColors(Palette.Gain, Palette.Loss, Palette.Warn, Color(0x14FFFFFF), Palette.Navy800, Palette.Navy800, Palette.Electric, Palette.TextLow)
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)
val InterDisplay = FontFamily(Font(R.font.inter_display_semibold, FontWeight.SemiBold))

/** Números tabulares (alinhados) para valores que mudam ao vivo. */
const val TNUM = "tnum"

private fun dark(bg: Color, card: Color, high: Color, outline: Color): ColorScheme = darkColorScheme(
    primary = Palette.Electric, onPrimary = Color(0xFF0A0A0B), primaryContainer = high, onPrimaryContainer = Palette.TextHi,
    secondary = Palette.ElectricSoft, onSecondary = Color(0xFF0A0A0B), secondaryContainer = high, onSecondaryContainer = Palette.TextHi,
    tertiary = Palette.TextMid, background = bg, onBackground = Palette.TextHi, surface = bg, onSurface = Palette.TextHi,
    surfaceVariant = high, onSurfaceVariant = Palette.TextMid, surfaceContainer = card, surfaceContainerHigh = high,
    surfaceContainerHighest = Palette.Navy600, surfaceContainerLow = card, surfaceContainerLowest = bg,
    outline = outline, outlineVariant = Color(0x1FFFFFFF), error = Palette.Loss, onError = Color.White, inverseSurface = Palette.TextHi, inverseOnSurface = bg,
    scrim = Color(0xCC000000),
)

private val graphite = dark(Palette.Navy900, Palette.Navy800, Palette.Navy700, Palette.Graphite)
private val amoled = dark(Palette.Black, Color(0xFF0D0D0E), Color(0xFF161618), Color(0xFF232325))

private val light: ColorScheme = lightColorScheme(
    primary = Color(0xFF0A0A0B), onPrimary = Color.White, primaryContainer = Color(0xFFE9E9EB), onPrimaryContainer = Color(0xFF0A0A0B),
    secondary = Color(0xFF3A3A3E), onSecondary = Color.White, secondaryContainer = Color(0xFFE9E9EB), onSecondaryContainer = Color(0xFF0A0A0B),
    tertiary = Color(0xFF5A5A60), background = Color(0xFFF2F2F3), onBackground = Color(0xFF0A0A0B),
    surface = Color(0xFFF2F2F3), onSurface = Color(0xFF0A0A0B), surfaceContainer = Color.White, surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainerHigh = Color(0xFFE9E9EB), surfaceContainerHighest = Color(0xFFDEDEE1), surfaceVariant = Color(0xFFE9E9EB),
    onSurfaceVariant = Color(0xFF55555B), outline = Color(0xFFCFCFD3), outlineVariant = Color(0xFFDADADD), error = Color(0xFFD02F3A),
)

private fun type(): Typography {
    fun t(size: Float, w: FontWeight = FontWeight.Normal, ls: Float = 0f, lh: Float = size * 1.35f, fam: FontFamily = Inter) =
        TextStyle(fontFamily = fam, fontWeight = w, fontSize = size.sp, letterSpacing = ls.sp, lineHeight = lh.sp, fontFeatureSettings = TNUM)
    return Typography(
        displayLarge = t(46f, FontWeight.SemiBold, -2.0f, 52f, InterDisplay),
        displayMedium = t(38f, FontWeight.SemiBold, -1.5f, 44f, InterDisplay),
        displaySmall = t(32f, FontWeight.SemiBold, -1.1f, 38f, InterDisplay),
        headlineSmall = t(23f, FontWeight.Bold, -0.6f, 28f),
        titleLarge = t(19.5f, FontWeight.Bold, -0.4f, 24f),
        titleMedium = t(15.5f, FontWeight.SemiBold, -0.15f, 21f),
        titleSmall = t(14f, FontWeight.SemiBold, 0f, 19f),
        bodyLarge = t(15f, FontWeight.Medium, lh = 21f),
        bodyMedium = t(13.5f, FontWeight.Medium, lh = 19f),
        bodySmall = t(12f, lh = 16f),
        labelLarge = t(13.5f, FontWeight.SemiBold, 0f),
        labelMedium = t(12f, FontWeight.SemiBold, 0.12f),
        labelSmall = t(10.5f, FontWeight.SemiBold, 0.25f),
    )
}

private val typography = type()

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun CoinPortrackerTheme(mode: ThemeMode, reduceMotion: Boolean = false, lowPower: Boolean = false, anim: com.coinportracker.settings.AnimPrefs = com.coinportracker.settings.AnimPrefs(), content: @Composable () -> Unit) {
    Motion.prefs = anim
    val scheme = schemeFor(mode)
    val extra = extraFor(mode)
    CompositionLocalProvider(LocalExtra provides extra, LocalReducedMotion provides false, LocalLowPower provides false, LocalAnim provides anim) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}

/** Cores auxiliares por tema (fora do Composable para poder ser verificada em testes de contraste). */
fun extraFor(mode: ThemeMode): ExtraColors = when (mode) {
    ThemeMode.LIGHT -> ExtraColors(
        gain = Color(0xFF0E8F52), loss = Color(0xFFD02F3A), warn = Color(0xFF9A6A00),
        cardBorder = Color(0x1A0A0A0B), cardTop = Color(0xF7FFFFFF), cardBottom = Color(0xEEF7F7F8),
        accentGlow = Color(0xFF0A0A0B), subtle = Color(0xFF6A6A70),
        card = Color.White, cardHigh = Color(0xFFE9E9EB), onAccent = Color.White, isDark = false,
        shimmer = Color(0x0F0A0A0B), divider = Color(0xFFE2E2E5),
        glassFillTop = Color(0xF2FFFFFF), glassFillBottom = Color(0xE6F6F6F7),
        glassBorderTop = Color(0xFFFFFFFF), glassBorderBottom = Color(0x1F0A0A0B),
        glassHighlight = Color(0x99FFFFFF), accent = Color(0xFF0A0A0B), innerCard = Color(0xFFF4F4F5),
    )
    ThemeMode.AMOLED -> ExtraColors(
        gain = Palette.Gain, loss = Palette.Loss, warn = Palette.Warn,
        cardBorder = Color(0x1FFFFFFF), cardTop = Color(0xE6111113), cardBottom = Color(0xDE070708),
        accentGlow = Palette.Electric, subtle = Palette.TextLow,
        card = Color(0xFF0D0D0E), cardHigh = Color(0xFF161618),
        shimmer = Color(0x14FFFFFF), divider = Color(0xFF1C1C1E),
        glassFillTop = Color(0xE6131315), glassFillBottom = Color(0xDC070708),
        glassBorderTop = Color(0x3DFFFFFF), glassBorderBottom = Color(0x0DFFFFFF),
        glassHighlight = Color(0x1AFFFFFF), accent = Palette.Electric, innerCard = Color(0xFF111113),
    )
    ThemeMode.NAVY -> ExtraColors(
        gain = Palette.Gain, loss = Palette.Loss, warn = Palette.Warn,
        cardBorder = Color(0x21FFFFFF), cardTop = Color(0xE61A1A1D), cardBottom = Color(0xDC101012),
        accentGlow = Palette.Electric, subtle = Palette.TextLow,
        card = Palette.Navy800, cardHigh = Palette.Navy700,
        shimmer = Color(0x16FFFFFF), divider = Color(0xFF222326),
        glassFillTop = Color(0xE01C1C1F), glassFillBottom = Color(0xD8111113),
        glassBorderTop = Color(0x42FFFFFF), glassBorderBottom = Color(0x0FFFFFFF),
        glassHighlight = Color(0x1CFFFFFF), accent = Palette.Electric, innerCard = Color(0x99202023),
    )
}

/** Esquema de cores do Material por tema (exposto para os testes de contraste). */
fun schemeFor(mode: ThemeMode): ColorScheme = when (mode) { ThemeMode.AMOLED -> amoled; ThemeMode.NAVY -> graphite; ThemeMode.LIGHT -> light }

/** Cores do interruptor (preto e branco). Desligado-ativo mantém contorno e polegar fortes; só o desabilitado fica cinza. */
@Immutable
data class SwitchTone(
    val checkedTrack: Color, val checkedThumb: Color, val checkedBorder: Color,
    val uncheckedTrack: Color, val uncheckedThumb: Color, val uncheckedBorder: Color,
    val disabledTrack: Color, val disabledThumb: Color, val disabledBorder: Color,
)

fun switchTone(scheme: ColorScheme, x: ExtraColors): SwitchTone {
    val ink = scheme.onSurface
    return SwitchTone(
        checkedTrack = ink, checkedThumb = scheme.background, checkedBorder = ink,
        uncheckedTrack = x.cardHigh, uncheckedThumb = ink.copy(alpha = 0.92f), uncheckedBorder = ink.copy(alpha = 0.78f),
        disabledTrack = ink.copy(alpha = 0.12f), disabledThumb = ink.copy(alpha = 0.26f), disabledBorder = ink.copy(alpha = 0.14f),
    )
}
