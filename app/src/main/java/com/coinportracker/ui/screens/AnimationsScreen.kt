package com.coinportracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coinportracker.settings.AnimCurve
import com.coinportracker.settings.AnimPrefs
import com.coinportracker.settings.NumberAnim
import com.coinportracker.settings.ScreenAnim
import com.coinportracker.ui.components.CpCard
import com.coinportracker.ui.components.SlotText
import com.coinportracker.ui.theme.LocalAnim
import com.coinportracker.ui.theme.LocalExtra
import com.coinportracker.ui.theme.LocalReducedMotion
import com.coinportracker.ui.theme.Palette
import kotlinx.coroutines.delay

internal fun speedLabel(v: Float): String = if (v == 1f) "velocidade normal" else "velocidade " + speedText(v)

internal fun speedText(v: Float): String = (if (v % 1f == 0f) v.toInt().toString() else v.toString().replace('.', ',')) + "×"

/** Número de demonstração que muda sozinho (sobe e desce) enquanto a tela está aberta. */
@Composable
private fun rememberDemoValue(): Double {
    var v by remember { mutableDoubleStateOf(7927.03) }
    LaunchedEffect(Unit) {
        val steps = doubleArrayOf(3.41, -1.87, 12.06, -6.52, 0.94, -9.13, 4.28)
        var i = 0
        while (true) { delay(1800); v += steps[i++ % steps.size] }
    }
    return v
}

private fun demoText(v: Double) = "R$ " + com.coinportracker.core.Fmt.num(v, 2)

/** Ajustes → Tema e animações: estilo dos números, curva, duração, transições, gráficos, vibração e velocidade global. */
@Composable
fun AnimationsSection(vm: com.coinportracker.ui.UiModel) {
    val h by vm.hub.collectAsStateWithLifecycle()
    val a = h.settings.anim
    fun set(f: (AnimPrefs) -> AnimPrefs) = vm.updateSettings { it.copy(anim = f(it.anim)) }
    val demo = rememberDemoValue()
    val numberOpts = remember { NumberAnim.entries.filter { it != NumberAnim.NONE } }
    val screenOpts = remember { ScreenAnim.entries.filter { it != ScreenAnim.NONE } }
    val activeNumber = if (a.number == NumberAnim.NONE) NumberAnim.ROLL else a.number
    val activeScreen = if (a.screen == ScreenAnim.NONE) ScreenAnim.SLIDE else a.screen

    CompositionLocalProvider(LocalReducedMotion provides false, LocalAnim provides a) {
        CpCard(Modifier.padding(top = 12.dp)) {
            Text("Prévia ao vivo", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            SlotText(demoText(demo), MaterialTheme.typography.displaySmall, spinOnFirst = -1)
        }
    }

    Group("Números") {
        numberOpts.forEach { n ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { set { it.copy(number = n) } }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioDot(activeNumber == n)
                Spacer(Modifier.width(12.dp))
                Text(n.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                CompositionLocalProvider(LocalReducedMotion provides false, LocalAnim provides a.copy(number = n)) {
                    Box(Modifier.widthIn(max = 130.dp)) {
                        SlotText(demoText(demo), MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, spinOnFirst = -1)
                    }
                }
            }
        }
        SliderRow("Duração", "${a.numberMs} ms", a.numberMs.toFloat(), AnimPrefs.MIN_MS.toFloat()..AnimPrefs.MAX_MS.toFloat()) { v ->
            set { it.copy(numberMs = (v / 10).toInt() * 10) }
        }
        ChoiceRow("Curva", AnimCurve.entries, a.curve, { it.label }) { c -> set { it.copy(curve = c) } }
    }

    Group("Transição entre telas") {
        ChoiceRow(null, screenOpts, activeScreen, { it.label }) { v -> set { it.copy(screen = v) } }
        SpeedRow("Velocidade", a.screenSpeed) { v -> set { it.copy(screenSpeed = v) } }
    }

    Group("Gráficos") {
        SpeedRow("Velocidade de desenho", a.chartSpeed) { v -> set { it.copy(chartSpeed = v) } }
    }

    Group("Toque e fluidez") {
        SwitchRow("Vibração tátil", "Ao percorrer gráficos e alternar saldos", a.haptics) { v -> set { it.copy(haptics = v) } }
        SpeedRow("Velocidade global", a.speed) { v -> set { it.copy(speed = v) } }
    }

    if (a != AnimPrefs()) TextButton(onClick = { set { AnimPrefs() } }, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text("Restaurar padrão") }
}

@Composable
private fun RadioDot(selected: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(if (selected) accent else LocalExtra.current.cardHigh)
            .border(1.dp, if (selected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary))
    }
}

@Composable
private fun SliderRow(title: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    var local by remember(v) { mutableFloatStateOf(v) }
    val disp = if (local == v) value else "${local.toInt() / 10 * 10} ms"
    Column(Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(LocalExtra.current.cardHigh)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(disp, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Slider(
            local,
            { local = it },
            valueRange = range,
            onValueChangeFinished = { onChange(local) },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = LocalExtra.current.cardHigh,
            ),
        )
    }
}

@Composable
private fun SpeedRow(title: String, v: Float, onChange: (Float) -> Unit) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        val opts = AnimPrefs.SPEEDS
        val sel = opts.minByOrNull { kotlin.math.abs(it - v) } ?: 1f
        com.coinportracker.ui.components.Segments(opts, sel, { speedText(it) }, onChange, Modifier.fillMaxWidth())
    }
}
