package com.xateenergia.vendedoresminum.presentation.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.xateenergia.vendedoresminum.presentation.components.MinumLogo
import com.xateenergia.vendedoresminum.presentation.components.MinumLogoVariant
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(700)
        onFinished()
    }

    // Fundo escuro da barra lateral do backoffice (--mn-sidebar) com o logo nas cores do manual.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MinumColors.Sidebar),
        contentAlignment = Alignment.Center
    ) {
        MinumLogo(
            variant = MinumLogoVariant.Brand,
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(MinumSizes.LogoLarge)
        )
    }
}
