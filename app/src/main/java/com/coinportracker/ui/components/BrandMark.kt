package com.coinportracker.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.coinportracker.R

/**
 * Marca CoinPortracker: "C" em pincelada branca com seta ascendente sobre preto — o mesmo vetor do ícone adaptativo
 * (res/drawable/ic_cp_foreground.xml), recortado no quadrado de cantos contínuos.
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(30)
    Box(
        modifier
            .clip(shape)
            .background(Brush.radialGradient(listOf(Color(0xFF1C1C1E), Color(0xFF0A0A0B), Color.Black)))
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), shape),
        contentAlignment = Alignment.Center,
    ) {
        // o vetor tem 108 unidades com a zona segura em 72: escala 1.5 mostra só a área visível do ícone
        Image(painterResource(R.drawable.ic_cp_foreground), contentDescription = "CoinPortracker", modifier = Modifier.fillMaxSize().scale(1.5f))
    }
}
