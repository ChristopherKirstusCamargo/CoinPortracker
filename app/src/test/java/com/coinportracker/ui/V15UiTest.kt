package com.coinportracker.ui

import com.coinportracker.ui.screens.SettingsCat
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** 15.0: dock mais alto e lente fluida; nomes curtos e sem textos de desenvolvedor nos Ajustes. */
class V15UiTest {
    @Test fun dockIsTallerAndReservesSpace() {
        assertTrue(DOCK_HEIGHT.value >= 72f)
        assertTrue(DOCK_RESERVED.value >= DOCK_HEIGHT.value + 18f)
    }

    @Test fun lensStretchIsSmoothBoundedAndRelaxesAtRest() {
        assertEquals("parada: sem alongamento", 0f, DockLens.stretch(2f, 2f, 0f), 0f)
        assertEquals("assentando: relaxa perto do destino", 0f, DockLens.stretch(2f, 2f, 9f), 0f)
        var last = 0f
        for (v in listOf(0.5f, 1f, 2f, 4f, 8f, 50f)) {
            val s = DockLens.stretch(0f, 3f, v)
            assertTrue("cresce com a velocidade", s >= last); assertTrue(s <= DockLens.MAX); last = s
        }
        assertTrue(DockLens.stretch(2.9f, 3f, 4f) < DockLens.stretch(1f, 3f, 4f))
    }

    @Test fun settingsTitlesAreShortStandardNames() {
        val titles = SettingsCat.entries.associate { it.key to it.title }
        assertEquals("Aparência", titles["aparencia"]); assertEquals("Banner", titles["banner"]); assertEquals("Valor investido", titles["portfolio"])
        assertEquals("Painel no PC", titles["webhost"]); assertEquals("Redes e dados", titles["rede"]); assertEquals("Alertas", titles["alertas"])
        SettingsCat.entries.forEach { assertTrue("título curto: ${it.title}", it.title.length <= 18) }
    }

    @Test fun settingsCopyHasNoDeveloperStyleExplanations() {
        val src = listOf("src/main/java/com/coinportracker/ui/screens/SettingsScreens.kt", "app/src/main/java/com/coinportracker/ui/screens/SettingsScreens.kt").map(::File).first { it.exists() }.readText()
        listOf("clicando", "você consegue", "Toque duas vezes no saldo do Início para alternar", "failover", "Web Host (PC)", "Quanto você pagou", "Usa as entradas de cada carteira")
            .forEach { assertFalse("texto informal/técnico: $it", src.contains(it, ignoreCase = true)) }
    }
}
