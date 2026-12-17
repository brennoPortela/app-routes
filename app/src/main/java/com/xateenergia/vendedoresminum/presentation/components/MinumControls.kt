package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles

/**
 * `.mn-btn--filter`: chip de filtro com contagem opcional. Selecionado, ganha
 * borda primaria e fundo de realce, como no Historico do backoffice.
 */
@Composable
fun MinumFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(MinumRadii.Control),
        color = if (selected) MinumColors.HoverTint else MinumColors.Surface,
        contentColor = if (selected) MinumColors.Dark else MinumColors.SecondaryContent,
        border = BorderStroke(MinumSizes.Border, if (selected) MinumColors.Primary else MinumColors.InputBorder)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = MinumSizes.ButtonSmallHeight - MinumSpacing.Xs)
                .padding(horizontal = MinumSpacing.Md + MinumSpacing.Xxs / 2),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Xs + MinumSpacing.Xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MinumTextStyles.ButtonSmall, maxLines = 1)
            count?.let {
                Text(
                    text = it.toString(),
                    style = MinumTextStyles.ButtonSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                    color = MinumColors.TextSecondary
                )
            }
        }
    }
}

/** Linha de chips de filtro com rolagem horizontal (`.mn-filters--chips`). */
@Composable
fun MinumFilterRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = MinumSpacing.ScreenHorizontal),
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * `.mn-seg2`: controle segmentado (raio, escopo). Cada opcao ocupa a mesma
 * largura e tem area de toque de 48 dp.
 */
@Composable
fun <T> MinumSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(MinumRadii.Control))
            .background(MinumColors.Track)
            .padding(MinumSpacing.Xxs + MinumSpacing.Xxs / 2)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)
    ) {
        options.forEach { option ->
            val isOn = option == selected
            val shape = RoundedCornerShape(MinumRadii.Small + MinumSpacing.Xxs / 2)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MinumSizes.TouchTarget - MinumSpacing.Sm)
                    .then(
                        if (isOn) {
                            Modifier.shadow(MinumSizes.CardElevation, shape, ambientColor = MinumColors.CardShadow, spotColor = MinumColors.CardShadow)
                        } else {
                            Modifier
                        }
                    )
                    .clip(shape)
                    .background(if (isOn) MinumColors.Surface else MinumColors.Track)
                    .selectable(
                        selected = isOn,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) }
                    )
                    .padding(horizontal = MinumSpacing.Sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(option),
                    style = MinumTextStyles.ButtonSmall.copy(
                        fontWeight = if (isOn) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal
                    ),
                    color = when {
                        !enabled -> MinumColors.TextDisabled
                        isOn -> MinumColors.Dark
                        else -> MinumColors.TextSecondary
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Cores de `.mn-input` para `OutlinedTextField`: fundo branco e foco primario. */
object MinumTextFieldDefaults {
    @Composable
    fun colors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MinumColors.Surface,
        unfocusedContainerColor = MinumColors.Surface,
        disabledContainerColor = MinumColors.DisabledOutlineContainer,
        errorContainerColor = MinumColors.Surface,
        focusedBorderColor = MinumColors.Primary,
        unfocusedBorderColor = MinumColors.InputBorder,
        disabledBorderColor = MinumColors.CardBorder,
        errorBorderColor = MinumColors.Danger,
        focusedTextColor = MinumColors.Text,
        unfocusedTextColor = MinumColors.Text,
        disabledTextColor = MinumColors.TextDisabled,
        cursorColor = MinumColors.Primary,
        focusedLabelColor = MinumColors.Dark,
        unfocusedLabelColor = MinumColors.TextSecondary,
        focusedLeadingIconColor = MinumColors.Dark,
        unfocusedLeadingIconColor = MinumColors.TextSecondary,
        focusedTrailingIconColor = MinumColors.Dark,
        unfocusedTrailingIconColor = MinumColors.TextSecondary,
        focusedPlaceholderColor = MinumColors.TextSecondary,
        unfocusedPlaceholderColor = MinumColors.TextSecondary,
        focusedSupportingTextColor = MinumColors.TextSecondary,
        unfocusedSupportingTextColor = MinumColors.TextSecondary
    )
}

/** `.mn-kpi__track` / `.mn-budget__track`: barra de progresso determinada. */
@Composable
fun MinumProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier
            .height(MinumSizes.ProgressHeight)
            .clip(RoundedCornerShape(MinumRadii.Control)),
        color = MinumColors.Primary,
        trackColor = MinumColors.ProgressTrack,
        strokeCap = StrokeCap.Round,
        // Barra continua como no CSS: sem o vao e o ponto final do Material 3.
        gapSize = MinumSpacing.None,
        drawStopIndicator = {}
    )
}

/** Progresso indeterminado (sincronizacao em segundo plano). */
@Composable
fun MinumBusyBar(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier
            .height(MinumSizes.ProgressHeight / 2)
            .clip(RoundedCornerShape(MinumRadii.Control)),
        color = MinumColors.Primary,
        trackColor = MinumColors.ProgressTrack
    )
}
