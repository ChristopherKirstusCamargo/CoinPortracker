package com.coinportracker.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout

/**
 * Painel do banner: [top] fica no alto e [bottom] (o saldo) fica SEMPRE encostado na base, em qualquer altura.
 * A altura é a maior entre a mínima recebida (altura escolhida do banner) e a soma do conteúdo: se o banner for
 * mais baixo que o conteúdo, o painel cresce; se for mais alto, o espaço livre fica entre o topo e o saldo.
 * Layout próprio em vez de Column + SpaceBetween para não depender de como a lista/pai repassa as restrições.
 */
@Composable
fun BottomPinnedPanel(modifier: Modifier = Modifier, top: @Composable () -> Unit, bottom: @Composable () -> Unit) {
    Layout(contents = listOf(top, bottom), modifier = modifier) { (topM, bottomM), c ->
        val loose = c.copy(minWidth = 0, minHeight = 0)
        val tp = topM.map { it.measure(loose) }
        val bp = bottomM.map { it.measure(loose) }
        val th = tp.maxOfOrNull { it.height } ?: 0
        val bh = bp.maxOfOrNull { it.height } ?: 0
        val w = if (c.hasBoundedWidth) c.maxWidth else maxOf(tp.maxOfOrNull { it.width } ?: 0, bp.maxOfOrNull { it.width } ?: 0)
        val h = maxOf(c.minHeight, th + bh).let { if (c.hasBoundedHeight) it.coerceAtMost(c.maxHeight) else it }
        layout(w, h) {
            tp.forEach { it.place(0, 0) }
            bp.forEach { it.place(0, h - bh) }
        }
    }
}
