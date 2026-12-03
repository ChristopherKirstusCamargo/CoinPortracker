package com.coinportracker.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.coinportracker.core.Decimals
import com.coinportracker.core.Fmt
import com.coinportracker.data.HubState
import com.coinportracker.domain.Currency
import com.coinportracker.ui.theme.LocalReducedMotion
import java.math.BigDecimal

fun HubState.goalProgress(): Pair<BigDecimal, Double>? {
    val target = settings.goal ?: return null
    // meta em US$ não depende do câmbio (antes sumia sem câmbio quando a exibição estava em R$)
    val fx = fx?.toDouble() ?: if (settings.goalCurrency == Currency.USD) 1.0 else return null
    val valueCur = when (settings.goalCurrency) {
        Currency.USD -> BigDecimal.valueOf(agg.totalUsd)
        Currency.BRL -> if (currency == Currency.BRL) conv(agg.totalUsd) ?: return null else BigDecimal.valueOf(agg.totalUsd * fx)
    }
    val pct = Decimals.pct(valueCur, target)?.toDouble() ?: return null
    return target to (pct / 100.0)
}

@Composable
fun GoalRing(h: HubState, onOpen: () -> Unit, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 42.dp) {
    val g = h.goalProgress() ?: return
    val frac = g.second.toFloat().coerceIn(0f, 1f)
    val anim by animateFloatAsState(frac, com.coinportracker.ui.theme.Motion.spatial(), label = "goal")
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val brush = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(com.coinportracker.ui.theme.Palette.Cyan, com.coinportracker.ui.theme.Palette.Violet)
    )
    Box(modifier.size(size).clip(CircleShape).clickable(onClick = onOpen), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 3.5.dp.toPx()
            val inset = sw / 2
            val arc = Size(this.size.width - sw, this.size.height - sw)
            drawArc(track, -90f, 360f, false, Offset(inset, inset), arc, style = Stroke(sw, cap = StrokeCap.Round))
            if (anim > 0f) drawArc(brush, -90f, 360f * anim, false, Offset(inset, inset), arc, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Text("${(g.second * 100).toInt().coerceIn(0, 100)}%", style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
fun GoalCard(h: HubState, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val g = h.goalProgress() ?: return
    val pct = (g.second * 100).toInt().coerceIn(0, 100)
    com.coinportracker.ui.components.CpCard(
        modifier = modifier,
        onClick = onOpen,
        padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        accentTint = com.coinportracker.ui.theme.Palette.Cyan,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalRing(h, onOpen, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Meta de patrimônio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${Fmt.money(g.first, h.settings.goalCurrency, h.hide)} · $pct% concluído", style = MaterialTheme.typography.titleSmall, maxLines = 1)
            }
        }
    }
}

@Composable
fun GoalDialog(h: HubState, onDismiss: () -> Unit, onEdit: () -> Unit) {
    val g = h.goalProgress()
    val target = h.settings.goal
    val cur = h.settings.goalCurrency
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Meta") },
        text = {
            Column {
                if (target != null && g != null) {
                    Text("Alvo ${Fmt.money(target, cur, h.hide)}")
                    Spacer(Modifier.height(6.dp))
                    val pct = (g.second * 100)
                    Text("${Fmt.num(pct, 1)}% do objetivo")
                } else Text("Defina um valor alvo em Ajustes.")
            }
        },
        confirmButton = { TextButton(onClick = onEdit) { Text("Ajustes") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}
