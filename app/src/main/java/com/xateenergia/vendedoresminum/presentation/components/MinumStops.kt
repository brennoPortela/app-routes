package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone

/** Papel da parada na sequencia, usado na cor do numero (`.mn-map__pin`). */
enum class MinumStopRole { Start, Middle, End, Neutral }

/** `.mn-stop__n`: numero da parada em circulo. */
@Composable
fun MinumStopBadge(
    order: Int,
    modifier: Modifier = Modifier,
    role: MinumStopRole = MinumStopRole.Neutral
) {
    val (container, content) = when (role) {
        MinumStopRole.Start -> MinumColors.MapStart to MinumColors.OnPrimary
        MinumStopRole.Middle -> MinumColors.MapStop to MinumColors.OnPrimary
        MinumStopRole.End -> MinumColors.MapEnd to MinumColors.OnPrimary
        MinumStopRole.Neutral -> MinumTone.Mint.colors.container to MinumColors.Dark
    }
    Box(
        modifier = modifier
            .size(MinumSizes.StopBadge)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Text(text = order.toString(), style = MinumTextStyles.StopNumber, color = content)
    }
}

/**
 * `.mn-stop`: linha de parada numerada com status a direita. Quando ha
 * [detail], a linha expande e recolhe ao toque, como no drawer do Historico.
 */
@Composable
fun MinumStopRow(
    order: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    role: MinumStopRole = MinumStopRole.Neutral,
    expanded: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    detail: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinumSizes.TouchTarget)
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(RoundedCornerShape(MinumRadii.Control))
                            .clickable(role = Role.Button, onClick = onClick)
                            .semantics {
                                if (detail != null) stateDescription = if (expanded) "Expandido" else "Recolhido"
                            }
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = MinumSpacing.Sm + MinumSpacing.Xxs / 2),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md - MinumSpacing.Xxs / 2),
            verticalAlignment = Alignment.Top
        ) {
            MinumStopBadge(order = order, role = role)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
                Text(text = title, style = MinumTextStyles.RowName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                subtitle?.let { Text(text = it, style = MinumTextStyles.RowSub, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            }
            trailing?.invoke(this)
            if (detail != null && onClick != null) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MinumColors.TextSecondary,
                    modifier = Modifier.size(MinumSizes.IconControl)
                )
            }
        }
        if (expanded && detail != null) {
            MinumStopDetail(content = detail)
        }
    }
}

/** `.mn-stop__detail`: painel interno com os atendimentos da parada. */
@Composable
fun MinumStopDetail(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(MinumRadii.Metric)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = MinumSizes.StopBadge + MinumSpacing.Md, bottom = MinumSpacing.Sm)
            .clip(shape)
            .background(MinumColors.Panel)
            .border(MinumSizes.Border, MinumColors.CardBorder, shape)
            .padding(horizontal = MinumSpacing.Md, vertical = MinumSpacing.Sm + MinumSpacing.Xxs),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
        content = content
    )
}

/**
 * `.mn-order`: item da ordem da rota com botoes para subir e descer.
 * [anchor] marca o prospecto principal, que nao muda de posicao.
 */
@Composable
fun MinumOrderRow(
    order: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    role: MinumStopRole = MinumStopRole.Neutral,
    highlight: Color? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val shape = RoundedCornerShape(MinumRadii.Control)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(highlight ?: MinumColors.Surface)
            .border(MinumSizes.Border, MinumColors.CardBorder, shape)
            .padding(start = MinumSpacing.Sm + MinumSpacing.Xxs, end = MinumSpacing.Xs, top = MinumSpacing.Xs, bottom = MinumSpacing.Xs),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm + MinumSpacing.Xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MinumStopBadge(order = order, role = role)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
            Text(text = title, style = MinumTextStyles.RowName, maxLines = 2, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(text = it, style = MinumTextStyles.RowSub, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        trailing?.invoke(this)
        if (onMoveUp != null || onMoveDown != null) {
            MinumOutlineIconButton(
                icon = Icons.Filled.KeyboardArrowUp,
                contentDescription = "Subir $title na ordem",
                onClick = { onMoveUp?.invoke() },
                enabled = onMoveUp != null
            )
            MinumOutlineIconButton(
                icon = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Descer $title na ordem",
                onClick = { onMoveDown?.invoke() },
                enabled = onMoveDown != null
            )
        }
    }
}

/** Papel visual de cada posicao de uma sequencia de [count] paradas. */
fun stopRoleFor(index: Int, count: Int): MinumStopRole = when {
    count <= 1 -> MinumStopRole.Start
    index == 0 -> MinumStopRole.Start
    index == count - 1 -> MinumStopRole.End
    else -> MinumStopRole.Middle
}
