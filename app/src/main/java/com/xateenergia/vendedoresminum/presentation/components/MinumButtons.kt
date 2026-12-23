package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone

/** Variantes de `.mn-btn`. */
enum class MinumButtonVariant { Primary, Secondary, Outline, Danger, SoftDanger }

/** `.mn-btn` (regular, 48 dp) e `.mn-btn--sm` (40 dp visiveis, 48 dp de toque). */
enum class MinumButtonSize { Regular, Small }

internal data class MinumButtonColors(
    val container: Color,
    val content: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
    val border: Color? = null,
    val disabledBorder: Color? = null
)

internal fun MinumButtonVariant.colors(): MinumButtonColors = when (this) {
    MinumButtonVariant.Primary -> MinumButtonColors(
        container = MinumColors.Action,
        content = MinumColors.OnPrimary,
        disabledContainer = MinumColors.DisabledContainer,
        disabledContent = MinumColors.TextSecondary
    )
    MinumButtonVariant.Secondary -> MinumButtonColors(
        container = MinumColors.SecondaryContainer,
        content = MinumColors.SecondaryContent,
        disabledContainer = MinumColors.DisabledOutlineContainer,
        disabledContent = MinumColors.TextDisabled
    )
    MinumButtonVariant.Outline -> MinumButtonColors(
        container = MinumColors.Panel,
        content = MinumColors.SecondaryContent,
        disabledContainer = MinumColors.DisabledOutlineContainer,
        disabledContent = MinumColors.TextDisabled,
        border = MinumColors.InputBorder,
        disabledBorder = MinumColors.CardBorder
    )
    MinumButtonVariant.Danger -> MinumButtonColors(
        container = MinumColors.Danger,
        content = MinumColors.OnPrimary,
        disabledContainer = MinumColors.DisabledOutlineContainer,
        disabledContent = MinumColors.TextDisabled
    )
    MinumButtonVariant.SoftDanger -> MinumButtonColors(
        container = MinumTone.Bad.colors.container,
        content = MinumTone.Bad.colors.content,
        disabledContainer = MinumColors.DisabledOutlineContainer,
        disabledContent = MinumColors.TextDisabled
    )
}

/**
 * Botao do sistema Minum. [loading] mostra um indicador no lugar do icone e
 * bloqueia novos toques, sem mudar o texto.
 */
@Composable
fun MinumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: MinumButtonVariant = MinumButtonVariant.Primary,
    size: MinumButtonSize = MinumButtonSize.Regular,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null
) {
    val palette = variant.colors()
    val isEnabled = enabled && !loading
    val border = when {
        palette.border == null -> null
        isEnabled -> BorderStroke(MinumSizes.Border, palette.border)
        else -> BorderStroke(MinumSizes.Border, palette.disabledBorder ?: palette.border)
    }
    val contentPadding = when (size) {
        MinumButtonSize.Regular -> PaddingValues(horizontal = MinumSpacing.Lg + MinumSpacing.Xs, vertical = MinumSpacing.Sm)
        MinumButtonSize.Small -> PaddingValues(horizontal = MinumSpacing.Md, vertical = MinumSpacing.Xs)
    }
    val minHeight = when (size) {
        MinumButtonSize.Regular -> MinumSizes.TouchTarget
        MinumButtonSize.Small -> MinumSizes.ButtonSmallHeight
    }
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = minHeight),
        // Pilula: ajuste do app (o .mn-btn do backoffice usa 9 px).
        shape = RoundedCornerShape(MinumRadii.Pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.container,
            contentColor = palette.content,
            disabledContainerColor = palette.disabledContainer,
            disabledContentColor = palette.disabledContent
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = MinumSizes.NoElevation,
            pressedElevation = MinumSizes.NoElevation,
            focusedElevation = MinumSizes.NoElevation,
            hoveredElevation = MinumSizes.NoElevation,
            disabledElevation = MinumSizes.NoElevation
        ),
        border = border,
        contentPadding = contentPadding
    ) {
        val iconSize = if (size == MinumButtonSize.Small) MinumSizes.IconSmall else MinumSizes.IconControl
        when {
            loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(iconSize),
                    strokeWidth = MinumSizes.Border * 2,
                    color = palette.disabledContent
                )
                Spacer(Modifier.width(MinumSpacing.Sm))
            }
            icon != null -> {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(iconSize))
                Spacer(Modifier.width(MinumSpacing.Sm))
            }
        }
        Text(
            text = text,
            style = if (size == MinumButtonSize.Small) MinumTextStyles.ButtonSmall else androidx.compose.material3.MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** `.mn-link-btn`: acao textual discreta dentro de cards e listas. */
@Composable
fun MinumTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    icon: ImageVector? = null
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(MinumRadii.Small),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (danger) MinumTone.Bad.colors.content else MinumColors.SecondaryContent,
            disabledContentColor = MinumColors.TextDisabled
        ),
        contentPadding = PaddingValues(horizontal = MinumSpacing.Sm, vertical = MinumSpacing.Xs)
    ) {
        icon?.let {
            Icon(imageVector = it, contentDescription = null, modifier = Modifier.size(MinumSizes.IconSmall))
            Spacer(Modifier.width(MinumSpacing.Xs))
        }
        Text(text = text, style = MinumTextStyles.ButtonSmall)
    }
}

/**
 * Botao de icone com contorno (`.mn-order .ic`, `.mn-btn--small-outline`):
 * caixa visivel pequena dentro de uma area de toque de 48 dp.
 */
@Composable
fun MinumOutlineIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(MinumRadii.Small)
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(MinumSizes.TouchTarget),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = MinumColors.SecondaryContent,
            disabledContentColor = MinumColors.TextDisabled
        )
    ) {
        Box(
            modifier = Modifier
                .size(MinumSizes.StopBadge + MinumSpacing.Xxs)
                .border(
                    MinumSizes.Border,
                    if (enabled) MinumColors.InputBorder else MinumColors.CardBorder,
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(MinumSizes.IconControl))
        }
    }
}
