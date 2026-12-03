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
 * Identidade Liquid Glass (iOS × One UI 8 × M3 Expressive × Phantom/Trust/Uniswap/Trezor):
 * vidro translúcido em camadas com bordas especulares direcionais, acento íris sutil e verde/vermelho nítidos.
 */
object Palette {
    val Black = Color(0xFF000000)
    val Ink = Color(0xFF07080D)
    val Navy900 = Color(0xFF07080D)
    val Navy800 = Color(0xFF111420)
    val Navy700 = Color(0xFF191D2D)
    val Navy600 = Color(0xFF23283C)
    val Graphite = Color(0xFF2B3148)
    val Electric = Color(0xFFEEF1FF)
    val ElectricSoft = Color(0xFFD6DCFF)
    val Violet = Color(0xFF8B7CFF)
    val VioletDeep = Color(0xFF211F38)
    val Cyan = Color(0xFF4DF2D8)
    val Indigo = Color(0xFF6366F1)
    val IndigoDeep = Color(0xFF1A1E3A)
    val Rose = Color(0xFFFF4D6A)
    val TextHi = Color(0xFFF6F7FB)
    val TextMid = Color(0xFFA0A8BC)
    val TextLow = Color(0xFF6B7387)
    val Gain = Color(0xFF22E58B)
    val Loss = Color(0xFFFF4D6A)
    val Warn = Color(0xFFFFB84D)
    val chart = listOf(
        Color(0xFF8B7CFF), Color(0xFF22E58B), Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFFFB7185),
        Color(0xFF60A5FA), Color(0xFFC084FC), Color(0xFF2DD4BF), Color(0xFFFB923C), Color(0xFF818CF8),
    )
    val chartLight = listOf(
        Color(0xFF5B4CE6), Color(0xFF0C9D61), Color(0xFF0284C7), Color(0xFFD97706), Color(0xFFE11D48),
        Color(0xFF2563EB), Color(0xFF9333EA), Color(0xFF0D9488), Color(0xFFEA580C), Color(0xFF4F46E5),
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
    val accent: Color = Palette.Violet,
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
    primary = Palette.Electric, onPrimary = Color(0xFF0B0B0B), primaryContainer = Palette.VioletDeep, onPrimaryContainer = Palette.TextHi,
    secondary = Palette.Violet, onSecondary = Color.Black, secondaryContainer = Color(0xFF262626), onSecondaryContainer = Palette.TextHi,
    tertiary = Palette.TextMid, background = bg, onBackground = Palette.TextHi, surface = bg, onSurface = Palette.TextHi,
    surfaceVariant = high, onSurfaceVariant = Palette.TextMid, surfaceContainer = card, surfaceContainerHigh = high,
    surfaceContainerHighest = Palette.Navy600, surfaceContainerLow = card, surfaceContainerLowest = bg,
    outline = outline, outlineVariant = Color(0x14FFFFFF), error = Palette.Loss, onError = Color.White, inverseSurface = Palette.TextHi, inverseOnSurface = bg,
)

private val graphite = dark(Palette.Navy900, Palette.Navy800, Palette.Navy700, Palette.Graphite)
private val amoled = dark(Palette.Black, Color(0xFF0C0D12), Color(0xFF161822), Color(0xFF252838))

private val light: ColorScheme = lightColorScheme(
    primary = Color(0xFF0D1117), onPrimary = Color.White, primaryContainer = Color(0xFFE4E8F2), onPrimaryContainer = Color(0xFF0D1117),
    secondary = Color(0xFF5B4CE6), tertiary = Color(0xFF525C6E), background = Color(0xFFF1F4F9), onBackground = Color(0xFF0D1117),
    surface = Color(0xFFF1F4F9), onSurface = Color(0xFF0D1117), surfaceContainer = Color.White, surfaceContainerLow = Color(0xFFF9FAFD),
    surfaceContainerHigh = Color(0xFFE7ECF4), surfaceContainerHighest = Color(0xFFDCE3EE), surfaceVariant = Color(0xFFE7ECF4),
    onSurfaceVariant = Color(0xFF525C6E), outline = Color(0xFFD0D7E3), outlineVariant = Color(0xFFE3E8F0), error = Color(0xFFDC2F49),
)

private fun type(): Typography {
    fun t(size: Float, w: FontWeight = FontWeight.Normal, ls: Float = 0f, lh: Float = size * 1.35f, fam: FontFamily = Inter) =
        TextStyle(fontFamily = fam, fontWeight = w, fontSize = size.sp, letterSpacing = ls.sp, lineHeight = lh.sp, fontFeatureSettings = TNUM)
    return Typography(
        displayLarge = t(46f, FontWeight.SemiBold, -1.6f, 52f, InterDisplay),
        displayMedium = t(38f, FontWeight.SemiBold, -1.2f, 44f, InterDisplay),
        displaySmall = t(32f, FontWeight.SemiBold, -0.9f, 38f, InterDisplay),
        headlineSmall = t(22f, FontWeight.Bold, -0.45f, 28f),
        titleLarge = t(19f, FontWeight.Bold, -0.35f, 24f),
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
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp), extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CoinPortrackerTheme(mode: ThemeMode, reduceMotion: Boolean = false, lowPower: Boolean = false, anim: com.coinportracker.settings.AnimPrefs = com.coinportracker.settings.AnimPrefs(), content: @Composable () -> Unit) {
    Motion.prefs = anim
    val scheme = when (mode) { ThemeMode.AMOLED -> amoled; ThemeMode.NAVY -> graphite; ThemeMode.LIGHT -> light }
    val extra = when (mode) {
        ThemeMode.LIGHT -> ExtraColors(
            gain = Color(0xFF0C9D61), loss = Color(0xFFDC2F49), warn = Color(0xFFD97706),
            cardBorder = Color(0x140F172A), cardTop = Color(0xF5FFFFFF), cardBottom = Color(0xE8F8FAFE),
            accentGlow = Color(0xFF5B4CE6), subtle = Color(0xFF7B8498),
            card = Color.White, cardHigh = Color(0xFFE9EEF6), onAccent = Color.White, isDark = false,
            shimmer = Color(0x0D0F172A), divider = Color(0x0F0F172A),
            glassFillTop = Color(0xF7FFFFFF), glassFillBottom = Color(0xEDF7F9FD),
            glassBorderTop = Color(0xFFFFFFFF), glassBorderBottom = Color(0x160F172A),
            glassHighlight = Color(0x88FFFFFF), accent = Color(0xFF5B4CE6), innerCard = Color(0xFFF0F4FA),
        )
        ThemeMode.AMOLED -> ExtraColors(
            gain = Palette.Gain, loss = Palette.Loss, warn = Palette.Warn,
            cardBorder = Color(0x1AFFFFFF), cardTop = Color(0xEB0E1017), cardBottom = Color(0xE008090D),
            accentGlow = Palette.Electric, subtle = Palette.TextLow,
            card = Color(0xFF0D0F16), cardHigh = Color(0xFF171A24),
            shimmer = Color(0x14FFFFFF), divider = Color(0x12FFFFFF),
            glassFillTop = Color(0xEB10121A), glassFillBottom = Color(0xE208090E),
            glassBorderTop = Color(0x2EFFFFFF), glassBorderBottom = Color(0x0BFFFFFF),
            glassHighlight = Color(0x14FFFFFF), accent = Palette.Violet, innerCard = Color(0xFF141722),
        )
        ThemeMode.NAVY -> ExtraColors(
            gain = Palette.Gain, loss = Palette.Loss, warn = Palette.Warn,
            cardBorder = Color(0x1CFFFFFF), cardTop = Color(0xE8161A28), cardBottom = Color(0xDC0E111B),
            accentGlow = Palette.Electric, subtle = Palette.TextLow,
            card = Palette.Navy800, cardHigh = Palette.Navy700,
            shimmer = Color(0x16FFFFFF), divider = Color(0x14FFFFFF),
            glassFillTop = Color(0xE6181C2B), glassFillBottom = Color(0xDC0F121D),
            glassBorderTop = Color(0x32FFFFFF), glassBorderBottom = Color(0x0CFFFFFF),
            glassHighlight = Color(0x16FFFFFF), accent = Palette.Violet, innerCard = Color(0x991E2336),
        )
    }
    CompositionLocalProvider(LocalExtra provides extra, LocalReducedMotion provides false, LocalLowPower provides false, LocalAnim provides anim) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}
