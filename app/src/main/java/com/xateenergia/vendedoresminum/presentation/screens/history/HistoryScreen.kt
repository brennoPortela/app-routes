package com.xateenergia.vendedoresminum.presentation.screens.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.domain.model.RouteHistoryStop
import com.xateenergia.vendedoresminum.domain.model.RouteHistorySummary
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.EmptyState
import com.xateenergia.vendedoresminum.presentation.components.MinumBottomSheet
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonSize
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonVariant
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumChip
import com.xateenergia.vendedoresminum.presentation.components.MinumDetailSection
import com.xateenergia.vendedoresminum.presentation.components.MinumFilterChip
import com.xateenergia.vendedoresminum.presentation.components.MinumFilterRow
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiCard
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiRow
import com.xateenergia.vendedoresminum.presentation.components.MinumMetricsGrid
import com.xateenergia.vendedoresminum.presentation.components.MinumMissingValue
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumRowDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumStatusPill
import com.xateenergia.vendedoresminum.presentation.components.MinumStopRow
import com.xateenergia.vendedoresminum.presentation.components.MinumTextButton
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumValueTone
import com.xateenergia.vendedoresminum.presentation.vocabulary.MinumFormat
import com.xateenergia.vendedoresminum.presentation.vocabulary.RouteVocabulary
import com.xateenergia.vendedoresminum.presentation.vocabulary.StatusLabel
import com.xateenergia.vendedoresminum.utils.Formatters
import kotlin.math.roundToLong

/**
 * Historico de rotas do vendedor. Visual de referencia: Historico do
 * backoffice, com KPIs do recorte, chips de situacao, lista em cards e o
 * detalhe da rota em folha inferior no lugar do painel lateral.
 */
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    HistoryContent(
        state = state,
        onBack = onBack,
        onUpdateRouteStatus = viewModel::updateRouteStatus
    )
}

/** Corpo sem ViewModel: usado pela tela e pelas capturas de tela dos testes. */
@Composable
internal fun HistoryContent(
    state: HistoryUiState,
    onBack: () -> Unit,
    onUpdateRouteStatus: (routeId: String, isCompleted: Boolean, reason: String?) -> Unit,
    initialOpenRouteId: String? = null
) {
    var selectedRouteForStatus by remember { mutableStateOf<RouteHistorySummary?>(null) }
    var openRouteId by rememberSaveable { mutableStateOf(initialOpenRouteId) }
    var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }

    val routeStatuses = remember(state.routes) {
        state.routes.associate { it.id to it.statusLabel() }
    }
    val visibleRoutes = state.routes.filter { route ->
        statusFilter == null || routeStatuses[route.id]?.label == statusFilter
    }

    AppScaffold(title = "Histórico de rotas", onBack = onBack) { padding ->
        if (state.routes.isEmpty()) {
            EmptyState(
                title = "Nenhuma rota planejada",
                message = "As rotas que você criar em Planejar nova visita aparecem aqui.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(vertical = MinumSpacing.Xl),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
            ) {
                item(key = "header") {
                    MinumPageHeader(
                        title = "Rotas e visitas",
                        lead = "Rotas e paradas registradas em campo. Toque em uma rota para ver paradas e feedbacks.",
                        modifier = Modifier.padding(horizontal = MinumSpacing.ScreenHorizontal)
                    )
                }
                item(key = "kpis") {
                    HistoryKpis(
                        routes = state.routes,
                        stopsByRouteId = state.stopsByRouteId,
                        routeStatuses = routeStatuses,
                        modifier = Modifier.padding(horizontal = MinumSpacing.ScreenHorizontal)
                    )
                }
                item(key = "filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)) {
                        Text(
                            text = "SITUAÇÃO",
                            style = MinumTextStyles.FieldLabel,
                            color = MinumColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = MinumSpacing.ScreenHorizontal)
                        )
                        MinumFilterRow {
                            MinumFilterChip(
                                label = "Todas",
                                selected = statusFilter == null,
                                count = state.routes.size,
                                onClick = { statusFilter = null }
                            )
                            RouteVocabulary.RouteStatusFilters.forEach { status ->
                                MinumFilterChip(
                                    label = status.label,
                                    selected = statusFilter == status.label,
                                    count = routeStatuses.values.count { it == status },
                                    onClick = { statusFilter = status.label }
                                )
                            }
                        }
                        Text(
                            text = "Exibindo ${visibleRoutes.size} de ${MinumFormat.count(state.routes.size, "rota", "rotas")}",
                            style = MinumTextStyles.Help,
                            modifier = Modifier.padding(horizontal = MinumSpacing.ScreenHorizontal)
                        )
                    }
                }
                if (visibleRoutes.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = "Nenhuma rota corresponde aos filtros",
                            message = "Ajuste ou limpe os filtros para visualizar outras rotas.",
                            actionLabel = "Limpar filtros",
                            onAction = { statusFilter = null }
                        )
                    }
                }
                items(visibleRoutes, key = { it.id }) { route ->
                    HistoryRouteCard(
                        route = route,
                        status = routeStatuses[route.id] ?: route.statusLabel(),
                        stops = state.stopsByRouteId[route.id].orEmpty(),
                        onClick = { openRouteId = route.id },
                        modifier = Modifier.padding(horizontal = MinumSpacing.ScreenHorizontal)
                    )
                }
            }
        }

        val openRoute = state.routes.firstOrNull { it.id == openRouteId }
        if (openRoute != null) {
            RouteDetailSheet(
                route = openRoute,
                status = routeStatuses[openRoute.id] ?: openRoute.statusLabel(),
                stops = state.stopsByRouteId[openRoute.id].orEmpty(),
                onDismiss = { openRouteId = null },
                onUpdateStatusClick = { selectedRouteForStatus = openRoute }
            )
        }

        selectedRouteForStatus?.let { route ->
            RouteStatusDialog(
                route = route,
                onDismiss = { selectedRouteForStatus = null },
                onSaveStatus = { isCompleted, reason ->
                    onUpdateRouteStatus(route.id, isCompleted, reason)
                    selectedRouteForStatus = null
                }
            )
        }
    }
}

private fun RouteHistorySummary.statusLabel(): StatusLabel =
    RouteVocabulary.routeStatus(status, isCompleted, notCompletedReason)

private fun RouteHistoryStop.hasOutcome(): Boolean =
    RouteVocabulary.stopStatus(visitStatus).let { it == RouteVocabulary.Visited || it == RouteVocabulary.NotVisited }

@Composable
private fun HistoryKpis(
    routes: List<RouteHistorySummary>,
    stopsByRouteId: Map<String, List<RouteHistoryStop>>,
    routeStatuses: Map<String, StatusLabel>,
    modifier: Modifier = Modifier
) {
    val totalStops = routes.sumOf { it.stopCount }
    val allStops = stopsByRouteId.values.flatten()
    val withOutcome = allStops.count { it.hasOutcome() }
    val completed = routeStatuses.values.count { it == RouteVocabulary.Completed }
    val notCompleted = routeStatuses.values.count { it == RouteVocabulary.NotCompleted }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)) {
        MinumKpiRow {
            MinumKpiCard(label = "Rotas no histórico", value = routes.size.toString(), modifier = Modifier.weight(1f))
            MinumKpiCard(label = "Clientes (paradas)", value = totalStops.toString(), modifier = Modifier.weight(1f))
        }
        MinumKpiRow {
            MinumKpiCard(
                label = "Concluídas",
                value = completed.toString(),
                tone = MinumValueTone.Good,
                modifier = Modifier.weight(1f)
            )
            MinumKpiCard(
                label = "Não realizadas",
                value = notCompleted.toString(),
                tone = MinumValueTone.Warn,
                modifier = Modifier.weight(1f)
            )
        }
        if (allStops.isNotEmpty()) {
            MinumKpiCard(
                label = "Paradas com resultado",
                value = "$withOutcome / ${allStops.size}",
                tone = MinumValueTone.Good,
                caption = "Cobertura de feedback · ${percent(withOutcome, allStops.size)}",
                progress = withOutcome.toFloat() / allStops.size,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HistoryRouteCard(
    route: RouteHistorySummary,
    status: StatusLabel,
    stops: List<RouteHistoryStop>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MinumCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
                Text(text = route.name, style = MinumTextStyles.RowName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    text = listOfNotNull(route.mainCustomerName, "criada em ${Formatters.dateTime(route.createdAt)}")
                        .joinToString(" · "),
                    style = MinumTextStyles.RowSub,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MinumStatusPill(status)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
            MinumChip(text = MinumFormat.count(route.stopCount, "parada", "paradas"))
            MinumChip(text = "raio ${route.radiusKm.toInt()} km")
            if (stops.isNotEmpty()) {
                MinumChip(text = "${stops.count { it.hasOutcome() }}/${stops.size} com resultado")
            }
        }
    }
}

@Composable
private fun RouteDetailSheet(
    route: RouteHistorySummary,
    status: StatusLabel,
    stops: List<RouteHistoryStop>,
    onDismiss: () -> Unit,
    onUpdateStatusClick: () -> Unit
) {
    val expandedStops = remember(route.id) { mutableStateMapOf<Int, Boolean>() }
    val locked = RouteVocabulary.hasRecordedExecution(
        routeStatus = route.status,
        isCompleted = route.isCompleted,
        notCompletedReason = route.notCompletedReason,
        stopStatuses = stops.map { it.visitStatus }
    )
    val visited = stops.count { RouteVocabulary.stopStatus(it.visitStatus) == RouteVocabulary.Visited }

    MinumBottomSheet(
        eyebrow = "Rota",
        title = route.name,
        subtitle = "${MinumFormat.count(route.stopCount, "parada", "paradas")} · criada em ${Formatters.dateTime(route.createdAt)}",
        onDismiss = onDismiss,
        headerTrailing = { MinumStatusPill(status) }
    ) {
        if (locked) {
            MinumCallout(
                tone = MinumCalloutTone.Info,
                title = RouteVocabulary.AUDIT_LOCK_TITLE,
                text = RouteVocabulary.AUDIT_LOCK_MESSAGE
            )
        }
        if (!route.isCompleted && !route.notCompletedReason.isNullOrBlank()) {
            MinumCallout(
                tone = MinumCalloutTone.Danger,
                title = "Motivo da não realização",
                text = route.notCompletedReason
            )
        }
        MinumButton(
            text = if (route.isCompleted || route.notCompletedReason != null) "Alterar status" else "Registrar status",
            onClick = onUpdateStatusClick,
            variant = MinumButtonVariant.Outline,
            size = MinumButtonSize.Small,
            icon = Icons.Default.Edit
        )

        MinumDetailSection(title = "Resumo da execução") {
            MinumMetricsGrid(
                items = listOf(
                    "Ponto de partida" to (route.mainCustomerName ?: MinumMissingValue),
                    "Paradas com resultado" to if (stops.isEmpty()) MinumMissingValue else "${stops.count { it.hasOutcome() }}/${stops.size}",
                    "Visitas concluídas" to if (stops.isEmpty()) MinumMissingValue else "$visited/${stops.size}",
                    "Criada em" to Formatters.dateTime(route.createdAt)
                )
            )
        }

        MinumDetailSection(title = "Planejamento") {
            MinumMetricsGrid(
                items = listOf(
                    "Distância prevista" to (route.distanceMeters?.let { Formatters.distance(it) } ?: MinumMissingValue),
                    "Tempo previsto" to (route.durationSeconds?.let { formatDuration(it) } ?: MinumMissingValue),
                    "Raio de seleção" to "${route.radiusKm.toInt()} km",
                    "Paradas" to route.stopCount.toString()
                )
            )
        }

        MinumDetailSection(title = "Paradas da rota") {
            if (stops.isEmpty()) {
                Text(text = "Nenhuma parada registrada para esta rota.", style = MinumTextStyles.Help)
            } else {
                Column {
                    stops.forEachIndexed { index, stop ->
                        if (index > 0) MinumRowDivider()
                        val expanded = expandedStops[index] == true
                        MinumStopRow(
                            order = stop.orderIndex,
                            title = stop.customerName ?: "Cliente não encontrado",
                            subtitle = stop.companyName?.takeIf { it.isNotBlank() },
                            expanded = expanded,
                            onClick = { expandedStops[index] = !expanded },
                            trailing = { MinumStatusPill(RouteVocabulary.stopStatus(stop.visitStatus), small = true) },
                            detail = { StopFeedbackDetail(stop) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StopFeedbackDetail(stop: RouteHistoryStop) {
    val hasDetail = stop.feedback != null || stop.feedbackAt != null ||
        (stop.feedbackLatitude != null && stop.feedbackLongitude != null)
    if (!hasDetail) {
        Text(text = "Nenhum atendimento registrado para esta parada.", style = MinumTextStyles.Help)
        return
    }
    stop.feedback?.let { feedback ->
        Text(text = "Feedback: $feedback", style = MinumTextStyles.Help, color = MinumColors.Text)
    }
    stop.feedbackAt?.let { timestamp ->
        Text(text = "Registrado em ${Formatters.dateTime(timestamp)}", style = MinumTextStyles.Help)
    }
    if (stop.feedbackLatitude != null && stop.feedbackLongitude != null) {
        Text(
            text = "Local: ${"%.5f".format(stop.feedbackLatitude)}, ${"%.5f".format(stop.feedbackLongitude)}",
            style = MinumTextStyles.Help
        )
    }
}

@Composable
private fun RouteStatusDialog(
    route: RouteHistorySummary,
    onDismiss: () -> Unit,
    onSaveStatus: (isCompleted: Boolean, reason: String?) -> Unit
) {
    var isCompleted by remember { mutableStateOf(route.isCompleted) }
    var notCompletedChoice by remember { mutableStateOf(!route.isCompleted && route.notCompletedReason != null) }
    var reason by remember { mutableStateOf(route.notCompletedReason ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val quickReasons = listOf(
        "Cliente ausente",
        "Problema no transporte",
        "Tempo insuficiente",
        "Cliente reagendou",
        "Endereço incorreto"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MinumColors.Surface,
        title = { Text("Status da rota", style = MinumTextStyles.SheetTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
            ) {
                Text(
                    text = "A rota \"${route.name}\" foi realizada?",
                    style = MinumTextStyles.Callout,
                    color = MinumColors.Text
                )

                Column(Modifier.selectableGroup()) {
                    StatusOption(
                        label = "Sim, rota realizada",
                        selected = isCompleted,
                        onClick = {
                            isCompleted = true
                            notCompletedChoice = false
                            errorMessage = null
                        }
                    )
                    StatusOption(
                        label = "Não realizada",
                        selected = notCompletedChoice,
                        onClick = {
                            isCompleted = false
                            notCompletedChoice = true
                            errorMessage = null
                        }
                    )
                }

                if (notCompletedChoice) {
                    Text(text = "Qual o motivo da não realização?", style = MinumTextStyles.CardTitle)

                    MinumFilterRow(contentPadding = PaddingValues(MinumSpacing.None)) {
                        quickReasons.forEach { quick ->
                            MinumFilterChip(
                                label = quick,
                                selected = reason == quick,
                                onClick = {
                                    reason = quick
                                    errorMessage = null
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = reason,
                        onValueChange = {
                            reason = it
                            errorMessage = null
                        },
                        label = { Text("Motivo da não realização *") },
                        placeholder = { Text("Descreva o motivo...") },
                        isError = errorMessage != null,
                        colors = MinumTextFieldDefaults.colors(),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )

                    errorMessage?.let { err ->
                        MinumCallout(tone = MinumCalloutTone.Danger, text = err)
                    }
                }
            }
        },
        confirmButton = {
            MinumButton(
                text = "Salvar",
                onClick = {
                    if (notCompletedChoice && reason.isBlank()) {
                        errorMessage = "Informe o motivo para salvar."
                    } else {
                        onSaveStatus(isCompleted, if (notCompletedChoice) reason.trim() else null)
                    }
                }
            )
        },
        dismissButton = {
            MinumTextButton(text = "Cancelar", onClick = onDismiss)
        }
    )
}

@Composable
private fun StatusOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = MinumSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MinumColors.Primary,
                unselectedColor = MinumColors.TextSecondary
            )
        )
        Text(
            text = label,
            style = MinumTextStyles.Callout,
            color = MinumColors.Text,
            modifier = Modifier.padding(start = MinumSpacing.Sm)
        )
    }
}

private fun percent(part: Int, total: Int): String {
    if (total <= 0) return "0%"
    val value = part * 1000L / total
    return "${value / 10},${value % 10}%"
}

private fun formatDuration(seconds: Double): String {
    val totalMinutes = (seconds / 60.0).roundToLong()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes.toString().padStart(2, '0')} min" else "$minutes min"
}
