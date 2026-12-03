package com.coinportracker.ui

import androidx.compose.foundation.selection.selectable

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.coinportracker.ui.screens.*
import com.coinportracker.ui.theme.Motion
import com.coinportracker.ui.theme.glassBackdrop
import dev.chrisbanes.haze.hazeSource
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer

enum class Tab(val route: String, val label: String, val icon: ImageVector, val iconSel: ImageVector) {
    // 15.0: ícones preenchidos nos dois estados (peso óptico forte no vidro); a seleção é marcada pela lente e pela cor
    HOME("home", "Início", Icons.Rounded.Home, Icons.Rounded.Home),
    ASSETS("assets", "Ativos", Icons.Rounded.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet),
    ANALYSIS("analysis", "Análise", Icons.Rounded.PieChart, Icons.Rounded.PieChart),
    ACTIVITY("activity", "Atividade", Icons.Rounded.SwapVert, Icons.Rounded.SwapVert),
    SETTINGS("settings", "Ajustes", Icons.Rounded.Tune, Icons.Rounded.Tune),
}

/** 15.0: dock mais alto (76 dp) com espaço reservado para o conteúdo não ficar por baixo. */
internal val DOCK_HEIGHT = 76.dp
internal val DOCK_RESERVED = 100.dp

/** Alongamento da lente do dock (função pura, testável). */
internal object DockLens {
    const val MAX = 0.30f
    /** Cresce com a velocidade (rampa suave desde o repouso) e relaxa perto do destino: sem saltos nem tremor no fim. */
    fun stretch(pos: Float, target: Float, velocity: Float): Float {
        val taper = (kotlin.math.abs(target - pos) * 3f).coerceAtMost(1f)
        return (kotlin.math.abs(velocity) * 0.04f).coerceAtMost(MAX) * taper
    }
}

@Composable
fun AppRoot(vm: MainViewModel) {
    val nav = rememberNavController()
    val snack = remember { SnackbarHostState() }
    val msg by vm.message.collectAsStateWithLifecycle()
    LaunchedEffect(msg) { msg?.let { snack.showSnackbar(it, withDismissAction = true); vm.toast(null) } }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    DockHost(nav, if (Tab.entries.any { it.route == route }) route else null, snack) { AppNav(nav, vm) }
}

/**
 * 14.0: o conteúdo é a fonte do vidro (hazeSource) e o dock flutua por cima dele, desfocando de verdade o que
 * rola por baixo. As telas de aba somam [com.coinportracker.ui.theme.LocalDockInset] ao fim da rolagem.
 */
@Composable
internal fun DockHost(nav: NavHostController, tabRoute: String?, snack: SnackbarHostState? = null, content: @Composable () -> Unit) {
    val haze = remember { dev.chrisbanes.haze.HazeState() }
    val bg = MaterialTheme.colorScheme.background
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val showDock = tabRoute != null
    val inset = if (showDock) navBottom + DOCK_RESERVED else 0.dp
    androidx.compose.runtime.CompositionLocalProvider(
        com.coinportracker.ui.theme.LocalHaze provides haze,
        com.coinportracker.ui.theme.LocalDockInset provides inset,
        LocalContentColor provides MaterialTheme.colorScheme.onBackground,
    ) {
        Box(Modifier.fillMaxSize().background(bg)) {
            Box(Modifier.fillMaxSize().hazeSource(haze).background(bg)) { content() }
            androidx.compose.animation.AnimatedVisibility(
                visible = showDock,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(0.8f, 520f)) { it } +
                    fadeIn(androidx.compose.animation.core.spring(1f, 1600f)),
                exit = androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.spring(1f, 900f)) { it } +
                    fadeOut(androidx.compose.animation.core.spring(1f, 3800f)),
            ) { BottomBar(nav, tabRoute) }
            if (snack != null) SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = inset)) { d ->
                Snackbar(d, shape = RoundedCornerShape(18.dp), containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface, actionColor = MaterialTheme.colorScheme.inverseOnSurface,
                    dismissActionContentColor = MaterialTheme.colorScheme.inverseOnSurface)
            }
        }
    }
}

/**
 * Dock flutuante Noir Glass: desfoque real, borda especular e uma lente branca translúcida que se estica na direção
 * do movimento (efeito líquido) e assenta com mola. Ativo = ícone preenchido branco; inativo = contorno cinza.
 */
@Composable
internal fun BottomBar(nav: NavHostController, route: String?) {
    val x = com.coinportracker.ui.theme.LocalExtra.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(DOCK_HEIGHT / 2)
    val dark = x.isDark
    val on = MaterialTheme.colorScheme.onSurface
    val off = MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)) {
        Box(Modifier.fillMaxWidth().height(DOCK_HEIGHT).glassBackdrop(shape, elevation = 22.dp)) {
            val tabs = Tab.entries
            val selected = tabs.indexOfFirst { it.route == route }.let { if (it < 0) 0 else it }
            BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
                val tabW = maxWidth / tabs.size
                val tabWPx = with(androidx.compose.ui.platform.LocalDensity.current) { tabW.toPx() }
                val pos = remember { androidx.compose.animation.core.Animatable(selected.toFloat()) }
                // mola com leve ultrapassagem; o alongamento acompanha a distância que falta (suave do início ao fim,
                // sem os picos da velocidade) e a lente volta ao formato de cápsula ao assentar
                LaunchedEffect(selected) { pos.animateTo(selected.toFloat(), androidx.compose.animation.core.spring(dampingRatio = 0.68f, stiffness = 420f)) }
                val lensShape = RoundedCornerShape(50)
                Box(
                    Modifier
                        .graphicsLayer {
                            translationX = pos.value * tabWPx
                            // estica no sentido do movimento e afina na vertical (volume constante) → lente "líquida"
                            val st = DockLens.stretch(pos.value, pos.targetValue, pos.velocity)
                            scaleX = 1f + st; scaleY = 1f - st * 0.30f
                        }
                        .width(tabW)
                        .fillMaxHeight()
                        .clip(lensShape)
                        .background(Brush.verticalGradient(listOf(
                            if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.07f),
                            if (dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.035f),
                        )))
                        .border(0.8.dp, Brush.linearGradient(listOf(
                            if (dark) Color.White.copy(alpha = 0.38f) else Color.White,
                            if (dark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.08f),
                        )), lensShape),
                )
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { t ->
                        val sel = route == t.route
                        val color by androidx.compose.animation.animateColorAsState(if (sel) on else off.copy(alpha = 0.85f), Motion.effectsFast(), label = "tc")
                        Column(
                            Modifier.weight(1f).fillMaxHeight().selectable(
                                selected = sel,
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                                role = androidx.compose.ui.semantics.Role.Tab,
                            ) {
                                if (Motion.haptics && !sel) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                TabNav.switchTab(nav, t.route)
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val sc = remember { androidx.compose.animation.core.Animatable(1f) }
                            LaunchedEffect(sel) { if (sel) { sc.snapTo(0.80f); sc.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 600f)) } }
                            Icon(if (sel) t.iconSel else t.icon, t.label, Modifier.size(26.dp).graphicsLayer { scaleX = sc.value; scaleY = sc.value }, tint = color)
                            Spacer(Modifier.height(4.dp))
                            com.coinportracker.ui.components.FitText(t.label, style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (sel) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.SemiBold), color = color, minScale = 0.8f)
                        }
                    }
                }
            }
        }
    }
}


@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
private fun AppNav(nav: NavHostController, vm: MainViewModel) {
    fun isTab(r: String?) = Tab.entries.any { it.route == r }
    androidx.compose.animation.SharedTransitionLayout {
        androidx.compose.runtime.CompositionLocalProvider(com.coinportracker.ui.theme.LocalSharedScope provides this) {
            NavHost(nav, startDestination = Tab.HOME.route,
                enterTransition = { if (isTab(initialState.destination.route) && isTab(targetState.destination.route)) Motion.tabEnter() else Motion.pushEnter(1) },
                exitTransition = { if (isTab(initialState.destination.route) && isTab(targetState.destination.route)) Motion.tabExit() else Motion.pushExit(1) },
                popEnterTransition = { Motion.pushEnter(-1) },
                popExitTransition = { Motion.pushExit(-1) }) {
                composable(Tab.HOME.route) { Shared(this) { HomeScreen(vm, nav) } }
                composable(Tab.ASSETS.route) { Shared(this) { HoldingsScreen(vm, nav) } }
                composable(Tab.ANALYSIS.route) { AnalysisScreen(vm, nav) }
                composable(Tab.ACTIVITY.route) { ActivityScreen(vm, nav) }
                composable(Tab.SETTINGS.route) { SettingsScreen(vm, nav) }
                composable("asset2/{key}", listOf(navArgument("key") { type = NavType.StringType })) { Shared(this) { AssetDetailV2(vm, nav, it.arguments!!.getString("key")!!) } }
                composable("position/{key}", listOf(navArgument("key") { type = NavType.StringType })) { Shared(this) { PositionScreen(vm, nav, it.arguments!!.getString("key")!!) } }
                composable("positionShare/{key}", listOf(navArgument("key") { type = NavType.StringType })) { PositionShareScreen(vm, nav, it.arguments!!.getString("key")!!) }
                composable("wallets2") { WalletsV2Screen(vm, nav) }
                composable("addWallet") { AddWalletScreen(vm, nav) }
                composable("banner") { BannerSettingsScreen(vm, nav) }
                composable("bannerRoll") { com.coinportracker.ui.screens.BannerRollScreen(vm, nav) }
                composable("market") { MarketScreen(vm, nav) }
                composable("coin/{id}", listOf(navArgument("id") { type = NavType.StringType })) { MarketCoinScreen(vm, nav, it.arguments!!.getString("id")!!) }
                composable("settings/{cat}", listOf(navArgument("cat") { type = NavType.StringType })) { SettingsCategoryScreen(vm, nav, it.arguments!!.getString("cat")!!) }
                composable("share") { ShareScreen(vm, nav) }
                composable("webhost") { com.coinportracker.ui.screens.WebHostScreen(vm, nav) }
                composable("receive") { ReceiveScreen(vm, nav) }
                composable("trimVideo") { VideoTrimScreen(nav) }
                composable("dev") { DevSettingsScreen(nav) }
                composable("dev/{section}", listOf(navArgument("section") { type = NavType.StringType })) { DevSettingsScreen(nav, it.arguments!!.getString("section")) }
                composable("pnl") { Shared(this) { PnlScreen(vm, nav) } }
                composable("contabil") { AccountingScreen(vm, nav) }
            }
        }
    }
}

@Composable
private fun Shared(scope: androidx.compose.animation.AnimatedVisibilityScope, content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(com.coinportracker.ui.theme.LocalNavScope provides scope, content = content)

/** Pull-to-refresh com indicador próprio: linha de luz que cresce com o gesto e varre enquanto atualiza (sem spinner). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Refreshable(refreshing: Boolean, onRefresh: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, state = state, indicator = { GlowIndicator(state, refreshing) }) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoxScope.GlowIndicator(state: PullToRefreshState, refreshing: Boolean) {
    // a varredura infinita só existe enquanto atualiza: antes ela pedia um quadro a cada 16 ms em todas as telas,
    // mesmo paradas (custo de bateria e de agendamento de quadros sem nada para mostrar)
    if (refreshing) { GlowSweep(); return }
    val c = MaterialTheme.colorScheme.primary
    Canvas(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(3.dp)) {
        val frac = state.distanceFraction.coerceIn(0f, 1f)
        if (frac == 0f) return@Canvas
        val w = size.width * frac
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, c.copy(alpha = 0.4f + 0.6f * frac), Color.Transparent), size.width / 2 - w / 2, size.width / 2 + w / 2),
            Offset(size.width / 2 - w / 2, size.height / 2), Offset(size.width / 2 + w / 2, size.height / 2), size.height, StrokeCap.Round)
    }
}

@Composable
private fun BoxScope.GlowSweep() {
    val c = MaterialTheme.colorScheme.primary
    val v = MaterialTheme.colorScheme.secondary
    val t = rememberInfiniteTransition(label = "sweep")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Canvas(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(3.dp)) {
        val w = size.width * 0.35f
        val x = -w + (size.width + w) * phase
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, c, v, Color.Transparent), x, x + w), Offset(x, size.height / 2), Offset(x + w, size.height / 2), size.height, StrokeCap.Round)
    }
}
