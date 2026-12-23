package com.xateenergia.vendedoresminum.presentation.screens.devtools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonSize
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonVariant
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumCardHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumPill
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.shared.field.FieldStopState
import com.xateenergia.vendedoresminum.shared.field.StopSyncState
import com.xateenergia.vendedoresminum.shared.visit.StopPhase

@Composable
fun DevToolsScreen(
    onBack: () -> Unit,
    viewModel: DevToolsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    DevToolsContent(
        state = state,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        onLoadSampleRoute = viewModel::loadSampleRoute,
        onAddStopHere = viewModel::addStopAtCurrentLocation,
        onPastedCoordinateChange = viewModel::onPastedCoordinateChange,
        onLeadIdChange = viewModel::onLeadIdChange,
        onAddStopFromPasted = viewModel::addStopFromPastedCoordinate,
        onSimulateFailureChange = viewModel::setSimulateFailure,
        onSendNow = viewModel::sendNow,
        onMarkAbsent = viewModel::markAbsent
    )
}

/** Conteudo do modo de teste, sem ViewModel (usado tambem nas capturas). */
@Composable
internal fun DevToolsContent(
    state: DevToolsUiState,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onLoadSampleRoute: () -> Unit,
    onAddStopHere: () -> Unit,
    onPastedCoordinateChange: (String) -> Unit,
    onAddStopFromPasted: () -> Unit,
    onSimulateFailureChange: (Boolean) -> Unit,
    onSendNow: () -> Unit,
    onMarkAbsent: (String) -> Unit,
    onLeadIdChange: (String) -> Unit = {}
) {
    AppScaffold(
        title = "Modo de teste",
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Xl),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg)
        ) {
            MinumCallout(
                tone = MinumCalloutTone.Warning,
                title = "Só no APK de debug",
                text = "Tudo aqui fica numa rota de teste separada. Sem servidor em Configurações, o envio é simulado."
            )

            MinumCard(modifier = Modifier.fillMaxWidth()) {
                MinumCardHeader(
                    title = "Paradas de teste",
                    help = "Carregue o exemplo ou crie paradas onde quiser. " +
                        "Depois abra Meu dia → Rota de teste para fazer o check-in no mapa."
                )
                MinumButton(
                    text = "Carregar rota de exemplo",
                    onClick = onLoadSampleRoute,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.leadId,
                    onValueChange = onLeadIdChange,
                    label = { Text("ID do lead no Odoo (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(MinumRadii.Control),
                    colors = MinumTextFieldDefaults.colors(),
                    modifier = Modifier.fillMaxWidth()
                )
                MinumButton(
                    text = "Criar parada onde estou",
                    onClick = onAddStopHere,
                    variant = MinumButtonVariant.Outline,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.pastedCoordinate,
                    onValueChange = onPastedCoordinateChange,
                    label = { Text("Coordenadas ou link do Google Maps") },
                    placeholder = { Text("-3.7319, -38.5267") },
                    singleLine = true,
                    shape = RoundedCornerShape(MinumRadii.Control),
                    colors = MinumTextFieldDefaults.colors(),
                    modifier = Modifier.fillMaxWidth()
                )
                MinumButton(
                    text = "Criar parada nessas coordenadas",
                    onClick = onAddStopFromPasted,
                    variant = MinumButtonVariant.Outline,
                    enabled = !state.isBusy && state.pastedCoordinate.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            MinumCard(modifier = Modifier.fillMaxWidth()) {
                val pending = state.stops.count { it.sync == StopSyncState.PENDING }
                val failed = state.stops.count { it.sync == StopSyncState.FAILED }
                val sent = state.stops.count { it.sync == StopSyncState.SENT }
                MinumCardHeader(
                    title = "Fila de envio",
                    help = "Pendentes: $pending · Com falha: $failed · Enviados: $sent."
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MinumSizes.TouchTarget)
                        .toggleable(
                            value = state.simulateFailure,
                            role = Role.Switch,
                            onValueChange = onSimulateFailureChange
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Simular falha no envio", style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
                        Text(
                            "Os itens ficam pendentes até você desligar.",
                            style = MinumTextStyles.Help,
                            color = MinumColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = state.simulateFailure,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MinumColors.Surface,
                            checkedTrackColor = MinumColors.Primary,
                            checkedBorderColor = MinumColors.Primary,
                            uncheckedThumbColor = MinumColors.TextSecondary,
                            uncheckedTrackColor = MinumColors.Track,
                            uncheckedBorderColor = MinumColors.InputBorder
                        )
                    )
                }
                MinumButton(
                    text = "Enviar agora",
                    onClick = onSendNow,
                    variant = MinumButtonVariant.Secondary,
                    enabled = !state.isBusy && pending + failed > 0,
                    loading = state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.stops.isEmpty()) {
                Text(
                    "Nenhuma parada de teste ainda.",
                    style = MinumTextStyles.Help,
                    color = MinumColors.TextSecondary
                )
            }
            state.stops.forEach { item ->
                TestStopCard(item = item, enabled = !state.isBusy, onMarkAbsent = { onMarkAbsent(item.stop.id) })
            }
        }
    }
}

@Composable
internal fun TestStopCard(item: FieldStopState, enabled: Boolean, onMarkAbsent: () -> Unit) {
    MinumCard(modifier = Modifier.fillMaxWidth()) {
        Text("${item.stop.order}. ${item.stop.title}", style = MinumTextStyles.CardTitle)
        val details = buildList {
            item.stop.displayAddress?.let(::add)
            item.stop.displayConsumptionKwh?.let { add("${it.formatKwh()} kWh") }
            item.stop.odooLeadId?.let { add("Lead $it") }
            addAll(item.stop.missingFields.map { it.label })
        }
        if (details.isNotEmpty()) {
            Text(details.joinToString(" · "), style = MinumTextStyles.Help, color = MinumColors.TextSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
            MinumPill(text = item.progress.phase.label(), tone = MinumTone.Neutral, small = true)
            item.sync?.let { sync -> MinumPill(text = sync.label, tone = sync.tone(), small = true) }
        }
        if (!item.progress.phase.isFinal) {
            MinumButton(
                text = "Registrar ausência (teste)",
                onClick = onMarkAbsent,
                variant = MinumButtonVariant.Outline,
                size = MinumButtonSize.Small,
                enabled = enabled
            )
        }
    }
}

private fun Double.formatKwh(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString().replace('.', ',')

private fun StopPhase.label(): String = when (this) {
    StopPhase.PENDING -> "Pendente"
    StopPhase.NAVIGATING -> "A caminho"
    StopPhase.ARRIVED -> "Chegou"
    StopPhase.CHECKED_IN -> "Em atendimento"
    StopPhase.VISITED -> "Visitada"
    StopPhase.ABSENT -> "Ausente"
    StopPhase.SKIPPED -> "Pulada"
}

private fun StopSyncState.tone(): MinumTone = when (this) {
    StopSyncState.LOCAL_DRAFT -> MinumTone.Neutral
    StopSyncState.PENDING -> MinumTone.Caution
    StopSyncState.FAILED -> MinumTone.Bad
    StopSyncState.SENT -> MinumTone.Good
    StopSyncState.SIMULATED -> MinumTone.Neutral
    StopSyncState.UNLINKED -> MinumTone.Caution
    StopSyncState.REJECTED -> MinumTone.Bad
}
