package com.xateenergia.vendedoresminum.presentation.screens.visit

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.xateenergia.vendedoresminum.R
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.presentation.utils.ExternalIntents

/**
 * Onde o vendedor e guiado, pelo `NAV_MODE` do `local.properties`:
 * `maps` (padrao) abre o app Google Maps, sem custo por destino;
 * `app` guia dentro do app pelo Navigation SDK, cobrado por destino.
 */
internal enum class NavigationMode {
    MapsApp,
    InApp;

    companion object {
        fun fromConfig(context: Context): NavigationMode {
            return when (context.getString(R.string.navigation_mode).trim().lowercase()) {
                "app" -> InApp
                else -> MapsApp
            }
        }
    }
}

/**
 * Navegacao pelo app Google Maps. O app continua dono do roteiro: mostra o mapa
 * com a rota planejada, a parada atual e as acoes, e abre o Maps para guiar ate
 * uma parada por vez. Ao chegar, o vendedor volta e toca no marcador do cliente
 * para registrar o atendimento.
 */
@Composable
internal fun MapsAppNavigationExperience(
    state: VisitUiState,
    modifier: Modifier,
    onStopNavigation: () -> Unit,
    onNextStop: () -> Unit,
    onShowPendingStops: () -> Unit,
    onStopMarkerClick: (Customer) -> Unit
) {
    val context = LocalContext.current
    val target = state.optimizedStops
        .firstOrNull { it.customer.id == state.navigationTargetCustomerId }
        ?.customer
    var openFailed by rememberSaveable { mutableStateOf(false) }
    val openMaps = { customer: Customer ->
        openFailed = !ExternalIntents.navigate(context, customer.navigationCoordinate)
    }

    // Abre o Maps sozinho a cada parada nova, mas so com a ficha de atendimento
    // fechada: depois de um atendimento o vendedor ainda ve a ficha antes de seguir.
    var lastOpenedTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    val attendanceOpen = state.attendancePanelMode != AttendancePanelMode.HIDDEN
    LaunchedEffect(target?.id, attendanceOpen) {
        if (target == null || attendanceOpen || lastOpenedTargetId == target.id) return@LaunchedEffect
        lastOpenedTargetId = target.id
        openMaps(target)
    }

    val presentation = when {
        target == null -> NavigationPresentationState(
            statusMessage = "Nenhuma parada ativa",
            statusDetail = "Escolha uma pendência para continuar."
        )
        openFailed -> NavigationPresentationState(
            statusMessage = "Não foi possível abrir o Google Maps",
            statusDetail = "Instale ou atualize o Google Maps e tente de novo.",
            canRetry = true
        )
        else -> NavigationPresentationState(
            statusMessage = "Guia pelo Google Maps",
            statusDetail = "Ao chegar, volte e toque no marcador do cliente para registrar o atendimento.",
            canRetry = true
        )
    }

    Box(modifier = modifier) {
        VisitMap(
            state = state,
            modifier = Modifier.fillMaxSize(),
            onMapClick = {},
            onMarkerClick = { customerId ->
                state.optimizedStops
                    .firstOrNull { it.customer.id == customerId }
                    ?.customer
                    ?.let(onStopMarkerClick)
            }
        )

        NavigationGuidanceOverlay(
            presentation = presentation,
            destinationName = target?.name,
            pendingStopCount = state.pendingStops().size,
            onNextStop = onNextStop,
            onShowPendingStops = onShowPendingStops,
            onStopNavigation = onStopNavigation,
            onRetry = { target?.let(openMaps) },
            onBottomPanelHeightChange = {},
            modifier = Modifier.fillMaxSize(),
            retryLabel = "Abrir Maps",
            // O tempo e a distancia restantes ficam no Google Maps.
            showMetrics = false
        )
    }
}
