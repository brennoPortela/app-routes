package com.xateenergia.vendedoresminum.presentation.screens.myday

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.domain.model.SharedRouteAssignment
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.EmptyState
import com.xateenergia.vendedoresminum.presentation.components.LoadingState
import com.xateenergia.vendedoresminum.presentation.components.MinumActionRow
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumCardHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumEyebrow
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiCard
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiRow
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumPill
import com.xateenergia.vendedoresminum.presentation.components.MinumProgressBar
import com.xateenergia.vendedoresminum.presentation.components.MinumRowDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumSectionTitle
import com.xateenergia.vendedoresminum.presentation.components.MinumStatusPill
import com.xateenergia.vendedoresminum.presentation.components.MinumStopRow
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumValueTone
import com.xateenergia.vendedoresminum.presentation.vocabulary.RouteVocabulary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Agenda de campo do vendedor. Esta tela nao cria rotas: ela mostra o que ja
 * foi atribuido, o que precisa de retorno e abre a navegacao da rota escolhida.
 * Visual de referencia: Dashboard do backoffice (KPIs, fila de acompanhamento
 * e rotas recentes).
 */
@Composable
fun MyDayScreen(
    onBack: () -> Unit,
    onOpenSharedRoute: (String) -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: MyDayViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val nowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000L)
        }
    }
    MyDayContent(
        state = state,
        nowMillis = nowMillis,
        onBack = onBack,
        onOpenSharedRoute = onOpenSharedRoute,
        onOpenCustomer = onOpenCustomer,
        onOpenCustomers = onOpenCustomers,
        onOpenHistory = onOpenHistory
    )
}

/** Corpo sem ViewModel: usado pela tela e pelas capturas de tela dos testes. */
@Composable
internal fun MyDayContent(
    state: MyDayUiState,
    nowMillis: Long,
    onBack: () -> Unit,
    onOpenSharedRoute: (String) -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenHistory: () -> Unit
) {

    AppScaffold(title = "Meu dia", onBack = onBack) { padding ->
        when {
            state.isLoading -> LoadingState(
                message = "Montando sua agenda...",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Xl),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xl)
            ) {
                MinumPageHeader(
                    eyebrow = "Agenda de campo",
                    title = "Sua operação hoje",
                    lead = formatAgendaDate(state.today)
                )

                state.error?.let { message ->
                    MinumCallout(tone = MinumCalloutTone.Danger, text = message)
                }

                MyDayPrimaryRoute(
                    route = state.priorityRoute,
                    onOpenRoute = onOpenSharedRoute
                )

                DayMetrics(
                    completedStops = state.completedStops,
                    remainingStops = state.remainingStops,
                    timeInRouteSeconds = state.timeInRouteSeconds(nowMillis)
                )

                RevisitSection(
                    revisits = state.revisitsDueToday,
                    onOpenCustomer = onOpenCustomer
                )

                SharedRoutesSection(
                    routes = state.agendaRoutes,
                    onOpenRoute = onOpenSharedRoute
                )

                Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)) {
                    MinumSectionTitle(title = "Atalhos")
                    MinumActionRow(
                        icon = Icons.Default.Groups,
                        title = "Clientes",
                        subtitle = "Busque dados, contatos e informações comerciais antes de sair.",
                        onClick = onOpenCustomers
                    )
                    MinumActionRow(
                        icon = Icons.Default.History,
                        title = "Histórico de rotas",
                        subtitle = "Revise visitas, feedbacks e rotas concluídas.",
                        onClick = onOpenHistory
                    )
                }
            }
        }
    }
}

@Composable
private fun MyDayPrimaryRoute(
    route: SharedRouteAssignment?,
    onOpenRoute: (String) -> Unit
) {
    val isInProgress = route?.status?.lowercase(Locale.ROOT) == "in_progress"
    MinumCard(modifier = Modifier.fillMaxWidth()) {
        if (route == null) {
            MinumCardHeader(
                eyebrow = "Prioridade da agenda",
                title = "Nenhuma rota pendente agora.",
                help = "As rotas enviadas pela administração vão aparecer aqui quando estiverem disponíveis."
            )
            return@MinumCard
        }

        // Progresso so desta rota; os numeros do dia inteiro ficam em "Meta do dia".
        val totalStops = route.stops.size
        val completedStops = route.resultCount()
        MinumCardHeader(
            eyebrow = if (isInProgress) "Rota em andamento" else "Prioridade da agenda",
            title = route.name,
            help = listOfNotNull(
                "$completedStops/$totalStops com resultado",
                route.dueDate?.let { "cumprir até ${formatDate(it)}" }
            ).joinToString(" · "),
            trailing = { MinumStatusPill(RouteVocabulary.routeStatus(route.status)) }
        )
        if (totalStops > 0) {
            MinumProgressBar(
                progress = completedStops.toFloat() / totalStops,
                modifier = Modifier.fillMaxWidth()
            )
        }
        route.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            MinumCallout(tone = MinumCalloutTone.Info, title = "Orientações", text = notes)
        }

        val nextStops = route.stops
            .sortedBy { it.order }
            .filterNot { it.status.lowercase(Locale.ROOT) in setOf("visited", "not_visited") }
            .take(NEXT_STOPS_PREVIEW)
        if (nextStops.isNotEmpty()) {
            MinumDivider()
            MinumEyebrow("Próximas paradas")
            Column {
                nextStops.forEachIndexed { index, stop ->
                    if (index > 0) MinumRowDivider()
                    MinumStopRow(
                        order = stop.order,
                        title = stop.customer.name,
                        subtitle = listOfNotNull(stop.customer.city, stop.customer.state)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                            .ifBlank { null },
                        trailing = { MinumStatusPill(RouteVocabulary.stopStatus(stop.status), small = true) }
                    )
                }
            }
        }

        MinumButton(
            text = if (isInProgress) "Continuar navegação" else "Iniciar navegação",
            onClick = { onOpenRoute(route.id) },
            icon = Icons.Default.DirectionsCar,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DayMetrics(
    completedStops: Int,
    remainingStops: Int,
    timeInRouteSeconds: Long
) {
    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)) {
        MinumSectionTitle(title = "Meta do dia")
        MinumKpiRow {
            MinumKpiCard(
                label = "Com resultado",
                value = completedStops.toString(),
                tone = MinumValueTone.Good,
                modifier = Modifier.weight(1f)
            )
            MinumKpiCard(
                label = "Restantes",
                value = remainingStops.toString(),
                tone = if (remainingStops > 0) MinumValueTone.Warn else MinumValueTone.Default,
                modifier = Modifier.weight(1f)
            )
        }
        MinumKpiCard(
            label = "Tempo em rota",
            value = if (timeInRouteSeconds > 0L) formatDuration(timeInRouteSeconds) else "-",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RevisitSection(
    revisits: List<MyDayRevisit>,
    onOpenCustomer: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)) {
        MinumSectionTitle(
            title = "Retornos de hoje",
            help = "Próximos passos registrados em campo, incluindo os atrasados.",
            trailing = if (revisits.isNotEmpty()) {
                {
                    val overdue = revisits.count { it.isOverdue }
                    if (overdue > 0) {
                        MinumPill(text = "$overdue em atraso", tone = MinumTone.Bad, small = true)
                    }
                }
            } else {
                null
            }
        )
        if (revisits.isEmpty()) {
            MinumCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Nenhum retorno programado para hoje.", style = MinumTextStyles.Help)
            }
        } else {
            MinumCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(MinumSpacing.None),
                verticalArrangement = Arrangement.Top
            ) {
                revisits.forEachIndexed { index, revisit ->
                    if (index > 0) MinumRowDivider()
                    RevisitItem(revisit = revisit, onClick = { onOpenCustomer(revisit.customer.id) })
                }
            }
        }
    }
}

/** `.mn-task` da fila de acompanhamento do Dashboard: linha tocavel dentro do card. */
@Composable
private fun RevisitItem(
    revisit: MyDayRevisit,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = MinumSpacing.Lg, vertical = MinumSpacing.Md + MinumSpacing.Xxs),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinumPill(
                text = if (revisit.isOverdue) "Em atraso" else "Hoje",
                tone = if (revisit.isOverdue) MinumTone.Bad else MinumTone.Mint,
                small = true
            )
            Text(
                text = "Prazo: ${formatDate(revisit.dueDate)}",
                style = MinumTextStyles.Help,
                color = if (revisit.isOverdue) MinumTone.Bad.colors.content else MinumColors.TextSecondary
            )
        }
        Text(
            text = revisit.customer.name,
            style = MinumTextStyles.RowName,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = revisit.nextAction,
            style = MinumTextStyles.Help,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(text = "Origem: ${revisit.routeName}", style = MinumTextStyles.RowSub)
    }
}

@Composable
private fun SharedRoutesSection(
    routes: List<SharedRouteAssignment>,
    onOpenRoute: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)) {
        MinumSectionTitle(
            title = "Rotas atribuídas",
            help = "Rotas preparadas pela administração para você."
        )
        if (routes.isEmpty()) {
            MinumCard(modifier = Modifier.fillMaxWidth()) {
                EmptyState(
                    title = "Nenhuma rota atribuída",
                    message = "Quando uma rota for enviada para você, ela aparecerá nesta agenda."
                )
            }
        } else {
            routes.forEach { route ->
                SharedRouteAgendaCard(route = route, onOpenRoute = onOpenRoute)
            }
        }
    }
}

@Composable
private fun SharedRouteAgendaCard(
    route: SharedRouteAssignment,
    onOpenRoute: (String) -> Unit
) {
    val isFinished = route.status.lowercase(Locale.ROOT) in setOf(
        "completed", "concluida", "not_completed", "nao_concluida"
    )
    val isInProgress = route.status.lowercase(Locale.ROOT) == "in_progress"

    MinumCard(modifier = Modifier.fillMaxWidth()) {
        MinumCardHeader(
            title = route.name,
            help = listOfNotNull(
                "${route.resultCount()}/${route.stops.size} paradas com resultado",
                route.dueDate?.let { "cumprir até ${formatDate(it)}" }
            ).joinToString(" · "),
            trailing = { MinumStatusPill(RouteVocabulary.routeStatus(route.status), small = true) }
        )
        MinumButton(
            text = when {
                isFinished -> "Rota encerrada"
                isInProgress -> "Continuar navegação"
                else -> "Iniciar navegação"
            },
            onClick = { onOpenRoute(route.id) },
            enabled = !isFinished,
            icon = Icons.Default.DirectionsCar,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun SharedRouteAssignment.resultCount(): Int =
    stops.count { it.status.lowercase(Locale.ROOT) in setOf("visited", "not_visited") }

private const val NEXT_STOPS_PREVIEW = 3

private val PtBr = Locale("pt", "BR")

private fun formatAgendaDate(isoDate: String): String = runCatching {
    LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", PtBr))
        .replaceFirstChar { it.titlecase(PtBr) }
}.getOrDefault(isoDate)

private fun formatDate(isoDate: String): String = runCatching {
    LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("dd/MM/yyyy", PtBr))
}.getOrDefault(isoDate)

private fun formatDuration(seconds: Long): String {
    val hours = seconds / 3_600L
    val minutes = (seconds % 3_600L) / 60L
    return when {
        hours > 0L -> "${hours}h ${minutes.toString().padStart(2, '0')} min"
        minutes > 0L -> "$minutes min"
        else -> "Agora"
    }
}
