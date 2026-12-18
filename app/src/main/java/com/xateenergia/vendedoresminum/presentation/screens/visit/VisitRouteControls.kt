package com.xateenergia.vendedoresminum.presentation.screens.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonVariant
import com.xateenergia.vendedoresminum.presentation.components.MinumEyebrow
import com.xateenergia.vendedoresminum.presentation.components.MinumFilterChip
import com.xateenergia.vendedoresminum.presentation.components.MinumTextButton
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.shared.visit.StopReason

/**
 * Rota pausada: a navegacao sai da tela (nada de guia nem de cobranca) e o
 * progresso fica onde estava. So existe fora do check-in.
 */
@Composable
internal fun PausedRoutePanel(
    nextStopName: String?,
    pendingStopCount: Int,
    onResume: () -> Unit,
    onStopNavigation: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(MinumSpacing.ScreenHorizontal),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(MinumRadii.Card),
            color = MinumColors.Surface,
            contentColor = MinumColors.Text,
            shadowElevation = MinumSizes.SheetShadow
        ) {
            Column(
                modifier = Modifier.padding(MinumSpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
            ) {
                MinumEyebrow("Rota pausada")
                Text(
                    text = nextStopName?.let { "Próxima parada: $it" } ?: "Nenhuma parada escolhida",
                    style = MinumTextStyles.CardTitle,
                    color = MinumColors.Dark
                )
                Text(
                    text = buildString {
                        append("A navegação está parada. Nada do que foi feito se perde.")
                        if (pendingStopCount > 0) {
                            append(if (pendingStopCount == 1) " Falta 1 parada." else " Faltam $pendingStopCount paradas.")
                        }
                    },
                    style = MinumTextStyles.Help,
                    color = MinumColors.TextSecondary
                )
                MinumButton(text = "Retomar rota", onClick = onResume, modifier = Modifier.fillMaxWidth())
                MinumTextButton(text = "Encerrar navegação", onClick = onStopNavigation, danger = true)
            }
        }
    }
}

/**
 * "Proxima" sem ter atendido a parada atual: pede o motivo (o mesmo da
 * ausencia; "Outro" exige texto). Oferece pausar no lugar de pular.
 */
@Composable
internal fun SkipStopDialog(
    stopName: String,
    onDismiss: () -> Unit,
    onSkip: (StopReason, String?) -> Unit,
    onPause: () -> Unit
) {
    var reason by remember { mutableStateOf<StopReason?>(null) }
    var note by remember { mutableStateOf("") }
    val problem = reason?.problemWith(note)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MinumColors.Surface,
        title = { Text("Pular $stopName?", style = MinumTextStyles.SheetTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
            ) {
                Text("Por que vai pular esta parada?", style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
                StopReason.entries.forEach { option ->
                    MinumFilterChip(
                        label = option.label,
                        selected = reason == option,
                        onClick = { reason = option }
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (reason?.requiresNote == true) "Explique o motivo" else "Observação (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(MinumRadii.Control),
                    colors = MinumTextFieldDefaults.colors()
                )
                Text(
                    text = when {
                        reason == null -> "Escolha um motivo"
                        problem != null -> problem
                        else -> "A parada volta para as pendências."
                    },
                    style = MinumTextStyles.Help,
                    color = MinumColors.TextSecondary
                )
                MinumTextButton(text = "Prefiro pausar a rota", onClick = onPause)
            }
        },
        confirmButton = {
            MinumButton(
                text = "Pular parada",
                onClick = { reason?.let { onSkip(it, note.trim().takeIf(String::isNotEmpty)) } },
                enabled = reason != null && problem == null,
                variant = MinumButtonVariant.Primary
            )
        },
        dismissButton = {
            MinumTextButton(text = "Cancelar", onClick = onDismiss)
        }
    )
}
