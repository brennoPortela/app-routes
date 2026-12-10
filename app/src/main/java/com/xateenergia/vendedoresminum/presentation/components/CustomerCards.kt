package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.NearbyCustomer
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.utils.Formatters

/** Cores de caixa de selecao alinhadas ao `accent-color: var(--mn-primary)` do CSS. */
@Composable
fun minumCheckboxColors() = CheckboxDefaults.colors(
    checkedColor = MinumColors.Primary,
    uncheckedColor = MinumColors.TextSecondary,
    checkmarkColor = MinumColors.OnPrimary,
    disabledCheckedColor = MinumColors.DisabledContainer,
    disabledUncheckedColor = MinumColors.TextDisabled
)

/**
 * Cliente proximo na selecao de paradas (linha da tabela "Selecionar
 * clientes" de Criar rota, em formato de card).
 */
@Composable
fun NearbyCustomerCard(
    item: NearbyCustomer,
    isSelected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    onDetailsClick: () -> Unit,
    onCallClick: () -> Unit,
    onNavigateClick: () -> Unit,
    showNavigateButton: Boolean = true,
    modifier: Modifier = Modifier
) {
    MinumCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onDetailsClick,
        selected = isSelected,
        contentPadding = PaddingValues(
            start = MinumSpacing.Xs,
            end = MinumSpacing.Xs,
            top = MinumSpacing.Sm,
            bottom = MinumSpacing.Sm
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = onSelectedChange,
                colors = minumCheckboxColors()
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
                ) {
                    Text(
                        text = item.customer.name,
                        style = MinumTextStyles.RowName,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MinumPill(text = Formatters.distance(item.distanceMeters), tone = MinumTone.Neutral, small = true, dot = false)
                }
                if (item.customer.fullAddress.isNotBlank()) {
                    Text(
                        text = item.customer.fullAddress,
                        style = MinumTextStyles.RowSub,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                item.routeOrder?.let { order ->
                    Text(
                        text = "Ordem sugerida: $order",
                        style = MinumTextStyles.RowSub,
                        color = MinumColors.SecondaryContent
                    )
                }
            }
            val iconColors = IconButtonDefaults.iconButtonColors(
                contentColor = MinumColors.SecondaryContent,
                disabledContentColor = MinumColors.TextDisabled
            )
            IconButton(onClick = onCallClick, enabled = !item.customer.phone.isNullOrBlank(), colors = iconColors) {
                Icon(Icons.Default.Call, contentDescription = "Ligar")
            }
            if (showNavigateButton) {
                IconButton(onClick = onNavigateClick, colors = iconColors) {
                    Icon(Icons.Default.Directions, contentDescription = "Navegar")
                }
            }
            IconButton(onClick = onDetailsClick, colors = iconColors) {
                Icon(Icons.Default.Info, contentDescription = "Detalhes")
            }
        }
    }
}

/** Linha da lista de clientes (tabela do backoffice convertida em card). */
@Composable
fun CustomerListCard(
    customer: Customer,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MinumCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = MinumSpacing.Lg, vertical = MinumSpacing.Md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
            ) {
                Text(
                    text = customer.name.ifBlank { "Cliente sem nome" },
                    style = MinumTextStyles.RowName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                customer.clientName
                    ?.takeIf { it.isNotBlank() && it != customer.name }
                    ?.let { company ->
                        Text(text = company, style = MinumTextStyles.RowSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                if (customer.fullAddress.isNotBlank()) {
                    Text(
                        text = customer.fullAddress,
                        style = MinumTextStyles.RowSub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val segment = customer.segment?.takeIf { it.isNotBlank() }
                val stage = (customer.pipelineStage ?: customer.status)?.takeIf { it.isNotBlank() }
                if (segment != null || stage != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        stage?.let { MinumPill(text = it, tone = MinumTone.Info, small = true, dot = false, modifier = Modifier.weight(1f, fill = false)) }
                        segment?.let { MinumChip(text = it, modifier = Modifier.weight(1f, fill = false)) }
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Abrir detalhes",
                tint = MinumColors.SecondaryContent
            )
        }
    }
}
