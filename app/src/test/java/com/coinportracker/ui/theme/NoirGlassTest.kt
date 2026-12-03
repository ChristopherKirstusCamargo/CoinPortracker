package com.coinportracker.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.coinportracker.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Regras do design 14.0 (Noir Glass): preto e branco, contraste legível, interruptores e molas. */
class NoirGlassTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05; val lb = b.luminance() + 0.05
        return max(la, lb).toDouble() / min(la, lb)
    }
    private fun achromatic(c: Color, tol: Float = 0.025f) = abs(c.red - c.green) <= tol && abs(c.green - c.blue) <= tol && abs(c.red - c.blue) <= tol
    private val modes = ThemeMode.entries

    @Test fun textContrastOnEveryTheme() = modes.forEach { m ->
        val s = schemeFor(m); val x = extraFor(m)
        assertTrue("$m texto/fundo", contrast(s.onSurface, s.background) >= 12.0)
        assertTrue("$m texto/cartão", contrast(s.onSurface, x.card) >= 12.0)
        assertTrue("$m secundário/fundo", contrast(s.onSurfaceVariant, s.background) >= 4.5)
        assertTrue("$m secundário/cartão", contrast(s.onSurfaceVariant, x.cardHigh) >= 4.5)
        assertTrue("$m botão primário", contrast(s.onPrimary, s.primary) >= 12.0)
    }

    @Test fun gainAndLossStayReadable() = modes.forEach { m ->
        val s = schemeFor(m); val x = extraFor(m)
        assertTrue("$m lucro", contrast(x.gain, s.background) >= 3.0)
        assertTrue("$m prejuízo", contrast(x.loss, s.background) >= 3.0)
        assertTrue("$m lucro no cartão", contrast(x.gain, x.card) >= 3.0)
        assertTrue("$m prejuízo no cartão", contrast(x.loss, x.card) >= 3.0)
    }

    @Test fun chromeIsBlackAndWhite() = modes.forEach { m ->
        val s = schemeFor(m); val x = extraFor(m)
        listOf(s.primary, s.onPrimary, s.secondary, s.background, s.surface, s.onSurface, s.onSurfaceVariant, s.outline,
            s.surfaceContainer, s.surfaceContainerHigh, x.card, x.cardHigh, x.innerCard, x.glassFillTop, x.glassFillBottom,
            x.glassBorderTop, x.glassBorderBottom, x.divider, x.accent, x.accentGlow).forEach { c ->
            assertTrue("$m cor com matiz: $c", achromatic(c))
        }
    }

    @Test fun legacyAccentAliasesAreNeutral() {
        listOf(Palette.Cyan, Palette.Indigo, Palette.Violet, Palette.VioletDeep, Palette.IndigoDeep, Palette.Electric, Palette.ElectricSoft)
            .forEach { assertTrue("alias colorido: $it", achromatic(it)) }
    }

    @Test fun allocationRampIsGreyAndDistinct() {
        listOf(Palette.chart to Color(0xFF141416), Palette.chartLight to Color.White).forEach { (ramp, bg) ->
            assertEquals(10, ramp.size)
            ramp.forEach { assertTrue("cinza: $it", achromatic(it)) }
            ramp.zipWithNext().forEach { (a, b) -> assertTrue("vizinhos parecidos: $a $b", abs(a.luminance() - b.luminance()) >= 0.08f) }
            ramp.forEach { assertTrue("fatia some no fundo: $it", contrast(it, bg) >= 1.35) }
        }
    }

    @Test fun offSwitchStillLooksActive_onlyDisabledIsGrey() = modes.forEach { m ->
        val s = schemeFor(m); val x = extraFor(m); val t = switchTone(s, x)
        val card = x.card
        val thumbOff = t.uncheckedThumb.compositeOver(t.uncheckedTrack.compositeOver(card))
        val borderOff = t.uncheckedBorder.compositeOver(card)
        val thumbDisabled = t.disabledThumb.compositeOver(card)
        assertTrue("$m polegar desligado visível", contrast(thumbOff, t.uncheckedTrack.compositeOver(card)) >= 4.5)
        assertTrue("$m contorno desligado forte", contrast(borderOff, card) >= 4.5)
        assertTrue("$m desabilitado mais apagado", contrast(thumbDisabled, card) < contrast(thumbOff, card) / 2)
        assertTrue("$m desabilitado é cinza baixo", t.disabledThumb.alpha <= 0.3f && t.disabledBorder.alpha <= 0.2f)
        assertTrue("$m ligado ≠ desligado", t.checkedTrack != t.uncheckedTrack)
        assertTrue("$m ligado: polegar contrasta", contrast(t.checkedThumb, t.checkedTrack) >= 12.0)
    }

    @Test fun motionTokensFollowExpressiveSpec() {
        assertEquals(1f, Motion.Tokens.EFFECTS_DAMPING, 0f)
        assertTrue(Motion.Tokens.SPATIAL_DAMPING < 1f && Motion.Tokens.SPATIAL_FAST_DAMPING < Motion.Tokens.SPATIAL_DAMPING)
        assertTrue(Motion.Tokens.EFFECTS_FAST_STIFFNESS > Motion.Tokens.EFFECTS_STIFFNESS && Motion.Tokens.EFFECTS_STIFFNESS > Motion.Tokens.EFFECTS_SLOW_STIFFNESS)
        listOf(Motion.effects<Float>(), Motion.effectsFast<Float>(), Motion.effectsSlow<Float>()).forEach {
            assertEquals("efeitos nunca passam do alvo", 1f, (it as SpringSpec).dampingRatio, 0f)
        }
    }

    @Test fun noFluidityRegressionVersus13() {
        // 13.0: spatial ζ0.84/k540, press ζ0.68/k620 → 14.0 nunca mais mole (rigidez ≥) nas mesmas preferências
        val spatial = Motion.spatial<Float>() as SpringSpec
        val press = Motion.press<Float>() as SpringSpec
        assertTrue(spatial.stiffness >= 540f)
        assertTrue(press.stiffness >= 620f)
        assertTrue((Motion.spatialFast<Float>() as SpringSpec).stiffness >= spatial.stiffness)
    }

    @Test fun transitionsAreDefined() {
        listOf(1, -1).forEach { d -> Motion.pushEnter(d); Motion.pushExit(d) }
        Motion.tabEnter(); Motion.tabExit(); Motion.fadeThrough()
    }

    private val res = File("src/main/res")

    /** Largura e altura lidas do cabeçalho IHDR do PNG. */
    private fun pngSize(f: File): Pair<Int, Int> {
        val b = f.readBytes()
        assertTrue("não é PNG: $f", b.size > 24 && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte())
        fun int(o: Int) = ((b[o].toInt() and 0xff) shl 24) or ((b[o + 1].toInt() and 0xff) shl 16) or ((b[o + 2].toInt() and 0xff) shl 8) or (b[o + 3].toInt() and 0xff)
        return int(16) to int(20)
    }

    @Test fun adaptiveIconHasForegroundBackgroundAndMonochrome() {
        listOf("ic_launcher.xml", "ic_launcher_round.xml").forEach { n ->
            val xml = File(res, "mipmap-anydpi-v26/$n").readText()
            assertTrue(xml.contains("@drawable/ic_cp_background"))
            assertTrue(xml.contains("@drawable/ic_cp_foreground"))
            assertTrue("ícone temático", xml.contains("<monochrome android:drawable=\"@drawable/ic_cp_monochrome\""))
        }
        val fg = File(res, "drawable/ic_cp_foreground.xml").readText()
        assertTrue(fg.contains("android:viewportWidth=\"108\"") && fg.contains("#FFFFFFFF"))
        assertTrue(File(res, "drawable/ic_cp_monochrome.xml").readText().contains("android:pathData"))
    }

    @Test fun iconMarkStaysInsideAdaptiveSafeZone() {
        // zona segura do ícone adaptativo: círculo de raio 33 em torno de (54, 54) no viewport de 108
        val d = Regex("android:pathData=\"([^\"]+)\"").find(File(res, "drawable/ic_cp_foreground.xml").readText())!!.groupValues[1]
        val pts = Regex("(-?\\d+\\.?\\d*),(-?\\d+\\.?\\d*)").findAll(d).map { it.groupValues[1].toDouble() to it.groupValues[2].toDouble() }.toList()
        assertTrue(pts.size > 100)
        val far = pts.maxOf { (x, y) -> kotlin.math.hypot(x - 54, y - 54) }
        assertTrue("fora da zona segura: $far", far <= 33.0)
        assertTrue("marca pequena demais: $far", far >= 26.0)
    }

    @Test fun legacyIconBitmapsExistForEveryDensity() {
        mapOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192).forEach { (d, px) ->
            listOf("ic_launcher.png", "ic_launcher_round.png").forEach { n ->
                val f = File(res, "mipmap-$d/$n"); assertTrue("$d/$n", f.exists())
                assertEquals(px to px, pngSize(f))
            }
        }
        assertEquals(512 to 512, pngSize(File("../design/icon/ic_launcher_512.png")))
    }

    @Test fun iconAndSplashBackgroundsAreBlack() {
        val colors = File(res, "values/colors.xml").readText()
        assertTrue(colors.contains("<color name=\"icon_background\">#FF000000</color>"))
        assertTrue(colors.contains("<color name=\"splash_background\">#FF000000</color>"))
    }

    @Test fun uiSourcesDoNotUseColouredAccents() {
        val ui = File("src/main/java/com/coinportracker/ui")
        val offenders = ui.walkTopDown().filter { it.isFile && it.extension == "kt" && it.parentFile.name != "theme" }
            .filter { Regex("Palette\\.(Cyan|Indigo|Violet|VioletDeep|IndigoDeep)\\b").containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertTrue("acento colorido em: $offenders", offenders.isEmpty())
    }

    @Test fun glassUsesRealBlurLibraryWithFallback() {
        val glass = File("src/main/java/com/coinportracker/ui/theme/Glass.kt").readText()
        assertTrue(glass.contains("hazeEffect") && glass.contains("fallbackTint"))
        val root = File("src/main/java/com/coinportracker/ui/AppRoot.kt").readText()
        assertTrue("conteúdo como fonte do vidro", root.contains(".hazeSource(haze)"))
        assertTrue("dock com desfoque real", root.contains("glassBackdrop(shape"))
    }
}
