package com.xateenergia.vendedoresminum.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Mapeamento dos tokens de `shared.css` para os papeis do Material 3. O app
 * tem somente tema claro, como os mockups.
 */
internal val MinumColorScheme: ColorScheme = lightColorScheme(
    primary = MinumColors.Primary,
    onPrimary = MinumColors.OnPrimary,
    primaryContainer = MinumTone.Mint.colors.container,
    onPrimaryContainer = MinumTone.Mint.colors.content,
    inversePrimary = MinumColors.Mint,
    secondary = MinumColors.Dark,
    onSecondary = MinumColors.OnPrimary,
    secondaryContainer = MinumColors.SecondaryContainer,
    onSecondaryContainer = MinumColors.SecondaryContent,
    tertiary = MinumColors.Link,
    onTertiary = MinumColors.OnPrimary,
    tertiaryContainer = MinumTone.Info.colors.container,
    onTertiaryContainer = MinumTone.Info.colors.content,
    background = MinumColors.Page,
    onBackground = MinumColors.Text,
    surface = MinumColors.Surface,
    onSurface = MinumColors.Text,
    surfaceVariant = MinumColors.Track,
    onSurfaceVariant = MinumColors.TextSecondary,
    surfaceTint = MinumColors.Surface,
    inverseSurface = MinumColors.Sidebar,
    inverseOnSurface = MinumColors.OnPrimary,
    error = MinumColors.Danger,
    onError = MinumColors.OnPrimary,
    errorContainer = MinumTone.Bad.colors.container,
    onErrorContainer = MinumTone.Bad.colors.content,
    outline = MinumColors.InputBorder,
    outlineVariant = MinumColors.CardBorder,
    scrim = MinumColors.Sidebar,
    surfaceBright = MinumColors.Surface,
    surfaceDim = MinumColors.Page,
    surfaceContainerLowest = MinumColors.Surface,
    surfaceContainerLow = MinumColors.Surface,
    surfaceContainer = MinumColors.Surface,
    surfaceContainerHigh = MinumColors.Surface,
    surfaceContainerHighest = MinumColors.Track
)

/**
 * Raios do CSS: campos e botoes 9 (`extraSmall`/`small`), cards 12
 * (`medium`/`large`) e folhas inferiores/dialogos 16 (`extraLarge`).
 */
internal val MinumShapes = Shapes(
    extraSmall = RoundedCornerShape(MinumRadii.Control),
    small = RoundedCornerShape(MinumRadii.Control),
    medium = RoundedCornerShape(MinumRadii.Card),
    large = RoundedCornerShape(MinumRadii.Card),
    extraLarge = RoundedCornerShape(MinumRadii.Sheet)
)

@Composable
fun MinumTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MinumColorScheme,
        typography = MinumTypography,
        shapes = MinumShapes,
        content = content
    )
}
