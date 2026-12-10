package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.presentation.vocabulary.RouteVocabulary
import com.xateenergia.vendedoresminum.presentation.vocabulary.StatusLabel

/**
 * `.mn-pill`: rotulo de status em capsula. O texto sempre acompanha a cor,
 * para que o status nao dependa so dela. [dot] desenha o ponto colorido antes
 * do texto (ajuste do app); contadores como "X/24" passam `dot = false`.
 */
@Composable
fun MinumPill(
    text: String,
    tone: MinumTone,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    dot: Boolean = true
) {
    val colors = tone.colors
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.container)
            .padding(
                horizontal = if (small) MinumSpacing.Sm + MinumSpacing.Xxs / 2 else MinumSpacing.Md - MinumSpacing.Xxs / 2,
                vertical = if (small) MinumSpacing.Xxs else MinumSpacing.Xxs + MinumSpacing.Xxs / 2
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(MinumSizes.IconSmall - MinumSpacing.Xxs))
        } else if (dot) {
            Box(
                modifier = Modifier
                    .size(MinumSizes.PillDot)
                    .clip(CircleShape)
                    .background(colors.dot)
            )
        }
        Text(
            text = text,
            style = if (small) MinumTextStyles.PillSmall else MinumTextStyles.Pill,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Pilula a partir do vocabulario compartilhado com o backoffice. */
@Composable
fun MinumStatusPill(
    status: StatusLabel,
    modifier: Modifier = Modifier,
    small: Boolean = false
) {
    MinumPill(text = status.label, tone = status.tone, modifier = modifier, small = small)
}

/**
 * Contador "X/24" de paradas, como em Criar rota. Fica vermelho acima do
 * limite; a selecao em si continua sob as regras atuais do aplicativo.
 */
@Composable
fun MinumStopLimitPill(
    count: Int,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    small: Boolean = false
) {
    val over = RouteVocabulary.isOverStopLimit(count)
    val counter = RouteVocabulary.stopCounter(count)
    MinumPill(
        text = prefix?.let { "$it · $counter" } ?: counter,
        tone = if (over) MinumTone.Bad else MinumTone.Info,
        modifier = modifier,
        small = small,
        dot = false,
        contentDescription = buildString {
            prefix?.let { append(it).append(". ") }
            append("$count de ${RouteVocabulary.MAX_STOPS} paradas")
            if (over) append(", acima do limite")
        }
    )
}

/** Variantes de `.mn-chip`: azul para origem administrativa, cinza para o restante. */
enum class MinumChipStyle { Blue, Grey }

/** `.mn-chip`: etiqueta pequena e retangular (origem da rota, segmento). */
@Composable
fun MinumChip(
    text: String,
    modifier: Modifier = Modifier,
    style: MinumChipStyle = MinumChipStyle.Grey
) {
    val shape = RoundedCornerShape(MinumRadii.Chip)
    val (container, content) = when (style) {
        MinumChipStyle.Blue -> MinumTone.Info.colors.container to MinumTone.Info.colors.content
        MinumChipStyle.Grey -> MinumColors.Track to MinumColors.TextSecondary
    }
    Text(
        text = text,
        style = MinumTextStyles.Chip,
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(shape)
            .background(container)
            .padding(horizontal = MinumSpacing.Sm - MinumSpacing.Xxs / 2, vertical = MinumSpacing.Xxs)
    )
}
