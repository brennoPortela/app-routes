package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone

/** Cabecalho de tela. Mantido pelo nome antigo; equivale a [MinumPageHeader]. */
@Composable
fun MinumSectionHeader(
    title: String,
    subtitle: String? = null,
    eyebrow: String? = null,
    modifier: Modifier = Modifier
) {
    MinumPageHeader(title = title, lead = subtitle, eyebrow = eyebrow, modifier = modifier)
}

/**
 * Atalho de navegacao (equivalente aos itens da barra lateral do backoffice):
 * card tocavel com icone, titulo, explicacao e seta.
 */
@Composable
fun MinumActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MinumCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinumSizes.TouchTarget),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = MinumSpacing.Lg, vertical = MinumSpacing.Md)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(MinumSizes.TouchTarget - MinumSpacing.Sm)
                    .clip(CircleShape)
                    .background(MinumTone.Mint.colors.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MinumColors.Dark,
                    modifier = Modifier.size(MinumSizes.IconControl)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
                Text(text = title, style = MinumTextStyles.CardTitle)
                Text(
                    text = subtitle,
                    style = MinumTextStyles.Help,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MinumColors.SecondaryContent
            )
        }
    }
}
