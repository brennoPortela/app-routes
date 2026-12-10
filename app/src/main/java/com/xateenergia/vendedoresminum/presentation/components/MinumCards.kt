package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumValueTone
import java.util.Locale

private val PtBr = Locale("pt", "BR")

/**
 * `.mn-card`: fundo branco, borda de 1 dp, raio 12 e sombra minima.
 * Com [onClick], o card inteiro vira area de toque. [selected] usa o realce
 * de linha aberta do backoffice (`.is-open`).
 */
@Composable
fun MinumCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(MinumSpacing.CardPadding),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(MinumSpacing.Md),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    val colors = CardDefaults.cardColors(
        containerColor = if (selected) MinumColors.HoverTint else MinumColors.Surface,
        contentColor = MinumColors.Text
    )
    // Sem borda: a sombra separa o card do fundo. A borda verde so marca a selecao.
    val border = if (selected) BorderStroke(MinumSizes.Border, MinumColors.Primary) else null
    val elevation = CardDefaults.cardElevation(defaultElevation = MinumSizes.NoElevation)
    val shadowModifier = modifier.shadow(
        elevation = MinumSizes.CardElevation,
        shape = shape,
        ambientColor = MinumColors.CardShadow,
        spotColor = MinumColors.CardShadow
    )
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = shadowModifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation,
            content = body
        )
    } else {
        Card(
            modifier = shadowModifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation,
            content = body
        )
    }
}

/** `.mn-card__head`: titulo do card, ajuda e um elemento a direita (pilula, botao). */
@Composable
fun MinumCardHeader(
    title: String,
    modifier: Modifier = Modifier,
    help: String? = null,
    eyebrow: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
        ) {
            eyebrow?.let { MinumEyebrow(it) }
            Text(
                text = title,
                style = MinumTextStyles.CardTitle,
                modifier = Modifier.semantics { heading() }
            )
            help?.let { Text(text = it, style = MinumTextStyles.Help) }
        }
        trailing?.invoke(this)
    }
}

/** `.mn-eyebrow`: rotulo curto de secao em maiusculas. */
@Composable
fun MinumEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MinumColors.TextSecondary
) {
    Text(
        text = text.uppercase(PtBr),
        style = MinumTextStyles.Eyebrow,
        color = color,
        modifier = modifier
    )
}

/** `.mn-page-head`: titulo da tela (21 sp, verde escuro) e frase de apoio. */
@Composable
fun MinumPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    lead: String? = null,
    eyebrow: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)
        ) {
            eyebrow?.let { MinumEyebrow(it) }
            Text(
                text = title,
                style = MinumTextStyles.PageTitle,
                modifier = Modifier.semantics { heading() }
            )
            lead?.let { Text(text = it, style = MinumTextStyles.PageLead) }
        }
        trailing?.invoke(this)
    }
}

/** `.mn-section__head`: titulo de secao com ajuda e um elemento a direita. */
@Composable
fun MinumSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    help: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
        ) {
            Text(
                text = title,
                style = MinumTextStyles.SectionTitle,
                modifier = Modifier.semantics { heading() }
            )
            help?.let { Text(text = it, style = MinumTextStyles.Help) }
        }
        trailing?.invoke(this)
    }
}

/** Divisor entre blocos de um card (`--mn-card-border`). */
@Composable
fun MinumDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = MinumSizes.Border, color = MinumColors.CardBorder)
}

/** Divisor entre linhas de uma lista (`.mn-stop`, `.mn-ptable td`). */
@Composable
fun MinumRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = MinumSizes.Border, color = MinumColors.RowDivider)
}

/**
 * `.mn-kpicard`: rotulo curto e numero grande. Use dois por linha no celular,
 * no lugar das grades de 3 ou 4 colunas do backoffice.
 */
@Composable
fun MinumKpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    tone: MinumValueTone = MinumValueTone.Default,
    caption: String? = null,
    progress: Float? = null
) {
    val shape = RoundedCornerShape(MinumRadii.Card)
    Column(
        modifier = modifier
            .shadow(
                elevation = MinumSizes.CardElevation,
                shape = shape,
                ambientColor = MinumColors.CardShadow,
                spotColor = MinumColors.CardShadow
            )
            .clip(shape)
            .background(MinumColors.Surface)
            .padding(horizontal = MinumSpacing.Lg, vertical = MinumSpacing.Md + MinumSpacing.Xs)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)
    ) {
        Text(text = label, style = MinumTextStyles.Help, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(text = value, style = MinumTextStyles.KpiCardValue, color = tone.color, maxLines = 1)
        caption?.let { Text(text = it, style = MinumTextStyles.KpiCaption) }
        progress?.let { MinumProgressBar(progress = it, modifier = Modifier.fillMaxWidth()) }
    }
}

/** Dois KPIs lado a lado, com a mesma altura. */
@Composable
fun MinumKpiRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
        content = content
    )
}

/** `.mn-metric`: par rotulo/valor das folhas de detalhe. */
@Composable
fun MinumMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(MinumRadii.Metric))
            .background(MinumColors.TileBackground)
            .padding(horizontal = MinumSpacing.Md, vertical = MinumSpacing.Sm + MinumSpacing.Xxs)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
    ) {
        Text(text = label, style = MinumTextStyles.MetricLabel)
        Text(text = value, style = MinumTextStyles.MetricValue)
    }
}

/** `.mn-metrics`: grade de duas colunas de [MinumMetric]. */
@Composable
fun MinumMetricsGrid(
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm + MinumSpacing.Xxs)) {
        items.chunked(2).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm + MinumSpacing.Xxs)
            ) {
                row.forEach { (label, value) ->
                    MinumMetric(
                        label = label,
                        value = value,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** `.mn-dsec`: secao de uma folha de detalhe, com titulo em maiusculas. */
@Composable
fun MinumDetailSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm + MinumSpacing.Xxs)) {
        Text(
            text = title.uppercase(PtBr),
            style = MinumTextStyles.Eyebrow,
            color = MinumColors.Dark,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

/**
 * `.mn-callout`: aviso com fundo, borda e texto do tom. [title] aparece em
 * negrito antes do texto, como nos mockups.
 */
@Composable
fun MinumCallout(
    tone: MinumCalloutTone,
    modifier: Modifier = Modifier,
    title: String? = null,
    text: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val shape = RoundedCornerShape(MinumRadii.Control)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tone.container)
            .border(MinumSizes.Border, tone.border, shape)
            .padding(horizontal = MinumSpacing.Md + MinumSpacing.Xxs, vertical = MinumSpacing.Sm + MinumSpacing.Xxs)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
    ) {
        title?.let {
            Text(
                text = it,
                style = MinumTextStyles.Callout.copy(fontWeight = FontWeight.Bold),
                color = tone.content
            )
        }
        text?.let { Text(text = it, style = MinumTextStyles.Callout, color = tone.content) }
        content?.invoke(this)
    }
}

/** Valor ausente exibido de forma consistente (`—` nos mockups). */
const val MinumMissingValue = "—"
