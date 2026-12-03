package com.coinportracker.ui.theme

import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay

/**
 * Especificação única de movimento a 120 Hz: física por molas (spring) e curvas enfatizadas.
 * As animações permanecem sempre ativas em todo o app.
 */
object Motion {
    @Volatile var prefs: com.coinportracker.settings.AnimPrefs = com.coinportracker.settings.AnimPrefs()
    fun d(ms: Int): Int = prefs.dur(ms)
    private fun sd(ms: Int): Int = prefs.dur(ms, prefs.screenSpeed)
    private fun sp(): Float = (prefs.speed).coerceIn(0.25f, 4f)
    const val SHORT = 140
    const val MEDIUM = 260
    const val LONG = 380
    const val STAGGER = 32
    val Emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecel: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccel: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    /**
     * Tokens de mola do Material 3 Expressive (14.0). *Spatial* move posição/tamanho/forma e pode passar levemente
     * do alvo; *effects* anima opacidade/cor com amortecimento crítico (nunca passa do alvo, sem "piscar").
     */
    object Tokens {
        const val SPATIAL_FAST_DAMPING = 0.6f; const val SPATIAL_FAST_STIFFNESS = 800f
        const val SPATIAL_DAMPING = 0.8f; const val SPATIAL_STIFFNESS = 380f
        const val SPATIAL_SLOW_DAMPING = 0.8f; const val SPATIAL_SLOW_STIFFNESS = 200f
        const val EFFECTS_DAMPING = 1f
        const val EFFECTS_FAST_STIFFNESS = 3800f; const val EFFECTS_STIFFNESS = 1600f; const val EFFECTS_SLOW_STIFFNESS = 800f
    }
    private fun k(base: Float) = base * sp() * sp()
    fun <T> spatialFast() = spring<T>(Tokens.SPATIAL_FAST_DAMPING, k(Tokens.SPATIAL_FAST_STIFFNESS))
    /** Spatial padrão do app: um pouco mais firme que o token puro para nunca ficar mais lento que a 13.0. */
    fun <T> spatial() = spring<T>(0.82f, k(560f))
    fun <T> spatialSlow() = spring<T>(Tokens.SPATIAL_SLOW_DAMPING, k(Tokens.SPATIAL_SLOW_STIFFNESS))
    fun <T> effects() = spring<T>(Tokens.EFFECTS_DAMPING, k(Tokens.EFFECTS_STIFFNESS))
    fun <T> effectsFast() = spring<T>(Tokens.EFFECTS_DAMPING, k(Tokens.EFFECTS_FAST_STIFFNESS))
    fun <T> effectsSlow() = spring<T>(Tokens.EFFECTS_DAMPING, k(Tokens.EFFECTS_SLOW_STIFFNESS))
    /** Toque: afunda rápido e volta com um quique curto (squish). */
    fun <T> press() = spring<T>(0.55f, k(900f))
    val itemPlacement get() = spring(dampingRatio = 0.86f, stiffness = 520f * sp() * sp(), visibilityThreshold = IntOffset.VisibilityThreshold)
    fun <T> fade(ms: Int = MEDIUM) = tween<T>(d(ms), easing = Standard)

    fun numberEasing(c: com.coinportracker.settings.AnimCurve): Easing = when (c) {
        com.coinportracker.settings.AnimCurve.SMOOTH -> EmphasizedDecel
        com.coinportracker.settings.AnimCurve.LINEAR -> LinearEasing
        com.coinportracker.settings.AnimCurve.EXPRESSIVE -> Emphasized
        com.coinportracker.settings.AnimCurve.SPRING -> CubicBezierEasing(0.34f, 1.36f, 0.64f, 1f)
    }

    fun <T> numberSpec(p: com.coinportracker.settings.AnimPrefs = prefs): FiniteAnimationSpec<T> =
        if (p.curve == com.coinportracker.settings.AnimCurve.SPRING) spring(dampingRatio = 0.72f, stiffness = 380f * (560f / p.dur(p.numberMs)).let { it * it })
        else tween(p.dur(p.numberMs), easing = numberEasing(p.curve))

    val haptics: Boolean get() = prefs.haptics

    /** Abas: entrada sobreposta, fade por mola sem overshoot + leve aproximação (sem flash em branco). */
    fun tabEnter(): EnterTransition = when (prefs.screen) {
        com.coinportracker.settings.ScreenAnim.FADE -> fadeIn(tween(sd(200), easing = EmphasizedDecel))
        else -> fadeIn(tween(sd(180), easing = EmphasizedDecel)) +
            scaleIn(spring(0.84f, 600f * sp() * sp()), initialScale = 0.965f)
    }

    fun tabExit(): ExitTransition = fadeOut(tween(sd(110), easing = EmphasizedAccel)) +
        scaleOut(spring(1f, 900f * sp() * sp()), targetScale = 1.015f)

    /** Telas internas: eixo compartilhado com mola spatial (posição) e fade com curva enfatizada (opacidade). */
    fun pushEnter(dir: Int = 1): EnterTransition = when (prefs.screen) {
        com.coinportracker.settings.ScreenAnim.FADE -> fadeIn(tween(sd(MEDIUM), easing = EmphasizedDecel))
        com.coinportracker.settings.ScreenAnim.SCALE ->
            scaleIn(spring(0.84f, 520f * sp() * sp()), initialScale = if (dir > 0) 0.93f else 1.05f) +
                fadeIn(tween(sd(190), easing = EmphasizedDecel))
        else ->
            slideInHorizontally(spring(0.86f, 500f * sp() * sp())) { (it * 0.28f * dir).toInt() } +
                scaleIn(spring(0.86f, 500f * sp() * sp()), initialScale = 0.985f) +
                fadeIn(tween(sd(200), easing = EmphasizedDecel))
    }

    fun pushExit(dir: Int = 1): ExitTransition = when (prefs.screen) {
        com.coinportracker.settings.ScreenAnim.FADE -> fadeOut(tween(sd(SHORT), easing = EmphasizedAccel))
        com.coinportracker.settings.ScreenAnim.SCALE ->
            scaleOut(spring(0.88f, 520f * sp() * sp()), targetScale = if (dir > 0) 1.03f else 0.94f) +
                fadeOut(tween(sd(SHORT), easing = EmphasizedAccel))
        else ->
            slideOutHorizontally(spring(0.90f, 500f * sp() * sp())) { (-it * 0.10f * dir).toInt() } +
                scaleOut(spring(0.9f, 500f * sp() * sp()), targetScale = 0.97f) +
                fadeOut(tween(sd(SHORT), easing = EmphasizedAccel))
    }

    fun fadeThrough(): ContentTransform =
        (fadeIn(tween(d(190), d(30), EmphasizedDecel)) + slideInVertically(spring(0.86f, 520f * sp() * sp())) { it / 4 }) togetherWith
            fadeOut(tween(d(90), easing = EmphasizedAccel))
}

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalAnim = staticCompositionLocalOf { com.coinportracker.settings.AnimPrefs() }
val LocalLowPower = staticCompositionLocalOf { false }

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedKey(key: String): Modifier {
    val s = LocalSharedScope.current ?: return this
    val a = LocalNavScope.current ?: return this
    return with(s) { this@sharedKey.sharedElement(rememberSharedContentState(key), a, boundsTransform = { _, _ -> spring(dampingRatio = 0.84f, stiffness = 440f) }) }
}

@Composable
fun rememberSystemReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember { runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false) }
}

/** Entrada escalonada em GPU pura com mola rápida. */
@Composable
fun Modifier.staggeredEntrance(index: Int, enabled: Boolean = true): Modifier {
    if (!enabled || index > 10) return this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (index > 0) delay(Motion.d(index * Motion.STAGGER).toLong())
        p.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 520f))
    }
    return this.graphicsLayer {
        val v = p.value
        alpha = (0.01f + 0.99f * v).coerceIn(0f, 1f)
        translationY = (1f - v) * 18f * density
        val sc = 0.97f + 0.03f * v
        scaleX = sc; scaleY = sc
    }
}

/** Revelação leve em GPU (sem jitter de escala para manter 120 Hz ao rolar). */
@Composable
fun Modifier.reveal(delayMs: Int = 0): Modifier {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        p.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 520f))
    }
    return this.graphicsLayer {
        val v = p.value
        alpha = (0.01f + 0.99f * v).coerceIn(0f, 1f)
        translationY = (1f - v) * 10f * density
    }
}

fun Modifier.parallax(offsetPx: () -> Float, factor: Float = 0.35f): Modifier = this.graphicsLayer { translationY = offsetPx() * factor }
