package com.xateenergia.vendedoresminum.presentation.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.MinumActionRow
import com.xateenergia.vendedoresminum.presentation.components.MinumBusyBar
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumCardHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiCard
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiRow
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumPill
import com.xateenergia.vendedoresminum.presentation.components.MinumSectionTitle
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumValueTone

/**
 * Inicio do aplicativo. A agenda operacional fica em Meu dia, enquanto esta
 * tela organiza os atalhos cotidianos do vendedor sem abrir uma rota por engano.
 * Visual de referencia: Dashboard do backoffice (KPIs em cards e atalhos).
 */
@Composable
fun HomeScreen(
    onMyDayClick: () -> Unit,
    onNewVisitClick: () -> Unit,
    onCustomersClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onLogoutClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    HomeContent(
        state = state,
        onMyDayClick = onMyDayClick,
        onNewVisitClick = onNewVisitClick,
        onCustomersClick = onCustomersClick,
        onSettingsClick = onSettingsClick,
        onHistoryClick = onHistoryClick,
        onLogoutClick = onLogoutClick
    )
}

/** Corpo sem ViewModel: usado pela tela e pelas capturas de tela dos testes. */
@Composable
internal fun HomeContent(
    state: HomeUiState,
    onMyDayClick: () -> Unit,
    onNewVisitClick: () -> Unit,
    onCustomersClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    AppScaffold(
        title = "Início",
        actions = {
            IconButton(onClick = onLogoutClick) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sair")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Xl),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xl)
        ) {
            MinumPageHeader(
                eyebrow = "Operação de campo",
                title = "Seu trabalho, organizado.",
                lead = "Acesse a agenda de hoje ou planeje uma nova visita quando precisar."
            )

            if (state.isSyncingCustomers) {
                Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
                    Text(text = "Atualizando sua carteira", style = MinumTextStyles.Help)
                    MinumBusyBar(modifier = Modifier.fillMaxWidth())
                }
            }

            state.syncMessage?.let { message ->
                MinumCallout(tone = MinumCalloutTone.Danger, text = message)
            }

            HomeAgendaCard(
                routeCount = state.activeSharedRoutes.size,
                stopCount = state.assignedStopsCount,
                onOpenMyDay = onMyDayClick
            )

            MinumKpiRow {
                MinumKpiCard(
                    label = "Rotas ativas",
                    value = state.activeSharedRoutes.size.toString(),
                    tone = MinumValueTone.Good,
                    modifier = Modifier.weight(1f)
                )
                MinumKpiCard(
                    label = "Na sua carteira",
                    value = state.customerCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)) {
                MinumSectionTitle(title = "Atalhos")
                MinumActionRow(
                    icon = Icons.Default.Map,
                    title = "Planejar nova visita",
                    subtitle = "Crie uma rota pontual com clientes próximos da sua carteira.",
                    onClick = onNewVisitClick
                )
                MinumActionRow(
                    icon = Icons.Default.Groups,
                    title = "Clientes",
                    subtitle = "Consulte contatos, dados comerciais e localização antes de sair.",
                    onClick = onCustomersClick
                )
                MinumActionRow(
                    icon = Icons.Default.History,
                    title = "Histórico de rotas",
                    subtitle = "Revise visitas, feedbacks e resultados anteriores.",
                    onClick = onHistoryClick
                )
                MinumActionRow(
                    icon = Icons.Default.Settings,
                    title = "Configurações",
                    subtitle = "Ajuste preferências do mapa, do aparelho e da sua conta.",
                    onClick = onSettingsClick
                )
            }
        }
    }
}

@Composable
private fun HomeAgendaCard(
    routeCount: Int,
    stopCount: Int,
    onOpenMyDay: () -> Unit
) {
    MinumCard(modifier = Modifier.fillMaxWidth()) {
        MinumCardHeader(
            eyebrow = "Meu dia",
            title = if (routeCount > 0) {
                "$routeCount ${if (routeCount == 1) "rota pronta" else "rotas prontas"} para você"
            } else {
                "Sua agenda de campo"
            },
            help = if (stopCount > 0) {
                "$stopCount clientes para acompanhar, com retornos e metas do dia."
            } else {
                "Veja rotas atribuídas, retornos marcados e seus acessos rápidos."
            },
            trailing = if (routeCount > 0) {
                { MinumPill(text = "$routeCount ativas", tone = MinumTone.Mint, small = true) }
            } else {
                null
            }
        )
        MinumButton(
            text = "Abrir Meu dia",
            onClick = onOpenMyDay,
            icon = Icons.Default.CalendarToday,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
