package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.xateenergia.vendedoresminum.R
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors

/** Logotipo Minum. Por padrao nas cores do manual ([MinumLogoVariant.Brand]). */
@Composable
fun MinumLogo(
    modifier: Modifier = Modifier,
    variant: MinumLogoVariant = MinumLogoVariant.Brand
) {
    Image(
        painter = painterResource(id = R.drawable.minum_logo),
        contentDescription = "Minum",
        contentScale = ContentScale.Fit,
        colorFilter = when (variant) {
            MinumLogoVariant.Brand -> null
            MinumLogoVariant.OnDark -> ColorFilter.tint(MinumColors.OnPrimary)
            MinumLogoVariant.Energy -> ColorFilter.tint(MinumColors.Accent)
        },
        modifier = modifier
    )
}

/**
 * [Brand]: cores oficiais do manual (verde-agua #00D2AE com a haste do "i" em
 * #009279), usada sobre o fundo escuro do login, da abertura e da verificacao.
 * [OnDark]: logo toda branca. [Energy]: logo toda verde-agua.
 */
enum class MinumLogoVariant { Brand, OnDark, Energy }
