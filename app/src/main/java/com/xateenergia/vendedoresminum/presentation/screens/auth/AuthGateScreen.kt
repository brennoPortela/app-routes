package com.xateenergia.vendedoresminum.presentation.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.xateenergia.vendedoresminum.presentation.components.MinumLogo
import com.xateenergia.vendedoresminum.presentation.components.MinumLogoVariant
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles

/** Verificacao de acesso: fundo escuro da barra lateral, logo e progresso. */
@Composable
fun AuthGateScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MinumColors.Sidebar)
            .padding(MinumSpacing.Xxl),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MinumLogo(
            variant = MinumLogoVariant.OnDark,
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(MinumSizes.LogoMedium)
        )
        Text(
            text = "Verificando acesso...",
            style = MinumTextStyles.PageLead,
            color = MinumColors.OnDark
        )
        CircularProgressIndicator(color = MinumColors.Accent, trackColor = MinumColors.Dark)
    }
}
