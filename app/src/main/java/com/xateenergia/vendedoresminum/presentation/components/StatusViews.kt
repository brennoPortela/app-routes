package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles

/**
 * `.mn-emptybox`: estado vazio centralizado, com titulo, explicacao e uma
 * acao opcional.
 */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MinumSpacing.Xl, vertical = MinumSpacing.Xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs, Alignment.CenterVertically)
    ) {
        Text(
            text = title,
            style = MinumTextStyles.SectionTitle,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = message,
            style = MinumTextStyles.Callout,
            color = MinumColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = MinumSizes.EmptyMessageMaxWidth)
        )
        if (actionLabel != null && onAction != null) {
            MinumButton(
                text = actionLabel,
                onClick = onAction,
                variant = MinumButtonVariant.Outline,
                modifier = Modifier.padding(top = MinumSpacing.Md)
            )
        }
    }
}

@Composable
fun LoadingState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(MinumSpacing.Xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg, Alignment.CenterVertically)
    ) {
        CircularProgressIndicator(color = MinumColors.Primary, trackColor = MinumColors.Track)
        Text(text = message, style = MinumTextStyles.Help, textAlign = TextAlign.Center)
    }
}
