package com.xateenergia.vendedoresminum.presentation.screens.sharedroutes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.domain.model.SharedRouteAssignment
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.EmptyState
import com.xateenergia.vendedoresminum.presentation.components.LoadingState
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumChip
import com.xateenergia.vendedoresminum.presentation.components.MinumChipStyle
import com.xateenergia.vendedoresminum.presentation.components.MinumDetailSection
import com.xateenergia.vendedoresminum.presentation.components.MinumMetricsGrid
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumRowDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumStatusPill
import com.xateenergia.vendedoresminum.presentation.components.MinumStopLimitPill
import com.xateenergia.vendedoresminum.presentation.components.MinumStopRow
import com.xateenergia.vendedoresminum.presentation.components.MinumTextButton
import com.xateenergia.vendedoresminum.presentation.components.stopRoleFor
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.vocabulary.MinumFormat
import com.xateenergia.vendedoresminum.presentation.vocabulary.RouteVocabulary

/** Paradas exibidas antes de "Ver todas" para manter o card curto no celular. */
private const val STOPS_PREVIEW = 5

@Composable
fun SharedRoutesScreen(
    onBack: () -> Unit,
    onStartRoute: (String) -> Unit,
    viewModel: SharedRoutesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    SharedRoutesContent(state = state, onBack = onBack, onStartRoute = onStartRoute)
}

/** Corpo sem ViewModel: usado pela tela e pelas capturas de tela dos testes. */
@Composable
internal fun SharedRoutesContent(
    state: SharedRoutesUiState,
    onBack: () -> Unit,
    onStartRoute: (String) -> Unit
) {

    AppScaffold(title = "Rotas compartilhadas", onBack = onBack) { padding ->
        val error = state.error
        when {
            state.isLoading -> LoadingState(
                message = "Carregando suas rotas...",
                modifier = Modifier.fillMaxSize().padding(padding)
            )

            error != null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(MinumSpacing.ScreenHorizontal)
            ) {
                MinumCallout(
                    tone = MinumCalloutTone.Danger,
                    title = "Não foi possível carregar suas rotas.",
                    text = error
                )
            }

            state.routes.isEmpty() -> EmptyState(
                title = "Nenhuma rota compartilhada",
                message = "Quando um administrador atribuir uma rota, ela aparecerá aqui.",
                modifier = Modifier.fillMaxSize().padding(padding)
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    horizontal = MinumSpacing.ScreenHorizontal,
                    vertical = MinumSpacing.Xl
                ),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
            ) {
                item {
                    MinumPageHeader(
                        eyebrow = "Atribuídas a você",
                        title = "Rotas para cumprir",
                        lead = "Rotas planejadas no backoffice e atribuídas pelo administrador."
                    )
                }
                items(state.routes, key = { it.id }) { route ->
                    SharedRouteCard(route = route, onStart = { onStartRoute(route.id) })
                }
            }
        }
    }
}

@Composable
private fun SharedRouteCard(route: SharedRouteAssignment, onStart: () -> Unit) {
    val status = RouteVocabulary.routeStatus(route.status)
    val isFinished = status == RouteVocabulary.Completed
    var showAllStops by rememberSaveable(route.id) { mutableStateOf(false) }
    val visibleStops = if (showAllStops) route.stops else route.stops.take(STOPS_PREVIEW)

    MinumCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)) {
                Text(
                    text = route.name,
                    style = MinumTextStyles.CardTitle,
                    color = MinumColors.Dark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = route.dueDate?.let { "Cumprir até ${MinumFormat.date(it)}" } ?: "Sem data definida",
                    style = MinumTextStyles.Help,
                    color = MinumColors.TextSecondary
                )
            }
            MinumStatusPill(status = status)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
            MinumStopLimitPill(count = route.stops.size, prefix = "Paradas", small = true)
            MinumChip(text = "Meta ${MinumFormat.percent(route.targetCompletionPercent)}", style = MinumChipStyle.Blue)
        }

        val metrics = buildList {
            add("Clientes" to MinumFormat.integer(route.stops.size))
            route.estimatedDurationSeconds?.let { add("Tempo estimado" to MinumFormat.duration(it)) }
            route.estimatedDistanceMeters?.let { add("Distância estimada" to MinumFormat.distance(it)) }
        }
        MinumMetricsGrid(items = metrics)

        route.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            MinumCallout(tone = MinumCalloutTone.Info, title = "Orientações", text = notes)
        }

        if (route.stops.isNotEmpty()) {
            MinumDetailSection(title = "Paradas da rota") {
                visibleStops.forEachIndexed { index, stop ->
                    if (index > 0) MinumRowDivider()
                    MinumStopRow(
                        order = stop.order,
                        title = stop.customer.name,
                        subtitle = stop.customer.city,
                        role = stopRoleFor(index, route.stops.size)
                    )
                }
                if (route.stops.size > STOPS_PREVIEW) {
                    MinumTextButton(
                        text = if (showAllStops) "Mostrar menos" else "Ver todas as ${route.stops.size} paradas",
                        onClick = { showAllStops = !showAllStops }
                    )
                }
            }
        }

        MinumButton(
            text = if (isFinished) "Rota concluída" else "Iniciar rota",
            onClick = onStart,
            enabled = !isFinished,
            icon = Icons.Default.DirectionsCar,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
