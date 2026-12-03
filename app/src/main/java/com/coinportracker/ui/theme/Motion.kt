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
    fun <T> spatial() = spring<T>(dampingRatio = 0.84f, stiffness = 540f * sp() * sp())
    fun <T> press() = spring<T>(dampingRatio = 0.68f, stiffness = 620f * sp() * sp())
    val itemPlacement get() = spring(dampingRatio = 0.88f, stiffness = 500f * sp() * sp(), visibilityThreshold = IntOffset.VisibilityThreshold)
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

    /** Abas: entrada imediata sobreposta com mola leve (sem flash em branco). */
    fun tabEnter(): EnterTransition = when (prefs.screen) {
        com.coinportracker.settings.ScreenAnim.FADE -> fadeIn(tween(sd(210), easing = EmphasizedDecel))
        else -> fadeIn(tween(sd(190), easing = EmphasizedDecel)) +
            scaleIn(spring(dampingRatio = 0.86f, stiffness = 520f * sp() * sp()), initialScale = 0.975f)
    }

    fun tabExit(): ExitTransition = fadeOut(tween(sd(120), easing = EmphasizedAccel))

    /** Telas internas: eixo compartilhado com física de mola a 120 Hz. */
    fun pushEnter(dir: Int = 1): EnterTransition = when (prefs.screen) {
        com.coinportracker.settings.ScreenAnim.FADE -> fadeIn(tween(sd(MEDIUM), easing = EmphasizedDecel))
        com.coinportracker.settings.ScreenAnim.SCALE ->
            scaleIn(spring(0.86f, 460f * sp() * sp()), initialScale = if (dir > 0) 0.94f else 1.04f) +
                fadeIn(tween(sd(200), easing = EmphasizedDecel))
        else ->
            slideInHorizontally(spring(0.88f, 440f * sp() * sp())) { (it * 0.24f * dir).toInt() } +
                fadeIn(tween(sd(220), easing = EmphasizedDecel))
    }

    fun pushExit(dir: Int = 1): ExitTransition = when (prefs.screen) {
        com.coinportracker.settings.ScreenAnim.FADE -> fadeOut(tween(sd(SHORT), easing = EmphasizedAccel))
        com.coinportracker.settings.ScreenAnim.SCALE ->
            scaleOut(spring(0.88f, 480f * sp() * sp()), targetScale = if (dir > 0) 1.03f else 0.95f) +
                fadeOut(tween(sd(SHORT), easing = EmphasizedAccel))
        else ->
            slideOutHorizontally(spring(0.90f, 460f * sp() * sp())) { (-it * 0.08f * dir).toInt() } +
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
        p.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 500f))
    }
    return this.graphicsLayer {
        val v = p.value
        alpha = 0.01f + 0.99f * v
        translationY = (1f - v) * 14f * density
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
        alpha = 0.01f + 0.99f * v
        translationY = (1f - v) * 8f * density
    }
}

fun Modifier.parallax(offsetPx: () -> Float, factor: Float = 0.35f): Modifier = this.graphicsLayer { translationY = offsetPx() * factor }
