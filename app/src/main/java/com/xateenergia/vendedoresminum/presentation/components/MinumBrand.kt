package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.xateenergia.vendedoresminum.R
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors

/** Logotipo Minum. Use [MinumLogoVariant.OnDark] sobre o verde escuro da barra lateral. */
@Composable
fun MinumLogo(
    modifier: Modifier = Modifier,
    variant: MinumLogoVariant = MinumLogoVariant.OnLight
) {
    Image(
        painter = painterResource(id = R.drawable.minum_logo),
        contentDescription = "Minum",
        contentScale = ContentScale.Fit,
        colorFilter = when (variant) {
            MinumLogoVariant.OnLight -> null
            MinumLogoVariant.OnDark -> ColorFilter.tint(MinumColors.OnPrimary)
            MinumLogoVariant.Energy -> ColorFilter.tint(MinumColors.Accent)
        },
        modifier = modifier
    )
}

enum class MinumLogoVariant { OnLight, OnDark, Energy }
