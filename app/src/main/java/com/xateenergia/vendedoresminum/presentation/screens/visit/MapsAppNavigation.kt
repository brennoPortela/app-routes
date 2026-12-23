package com.xateenergia.vendedoresminum.presentation.screens.visit

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.xateenergia.vendedoresminum.R
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.presentation.components.MinumStopBadge
import com.xateenergia.vendedoresminum.presentation.components.MinumStopRole
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.utils.ExternalIntents
import com.xateenergia.vendedoresminum.shared.navigation.NavigationMode
import com.xateenergia.vendedoresminum.shared.navigation.StraightLine
import com.xateenergia.vendedoresminum.shared.visit.ArrivalCheck
import com.xateenergia.vendedoresminum.shared.visit.ArrivalPolicy

/**
 * Onde o vendedor e guiado, pelo `NAV_MODE` (padrao `app`) e pela chave do Google:
 * `app` guia dentro do app pelo Navigation SDK, cobrado por destino;
 * `maps` abre o app Google Maps; sem chave, o app avisa e segue sem o SDK.
 */
internal fun navigationModeFromConfig(context: Context): NavigationMode =
    NavigationMode.resolve(
        configuredMode = context.getString(R.string.navigation_mode),
        apiKey = context.getString(R.string.google_maps_api_key)
    )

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
    val pending = state.pendingStops()
    val openCustomer = state.openAttendanceCustomer()
    LaunchedEffect(target?.id, attendanceOpen) {
        if (target == null || attendanceOpen || lastOpenedTargetId == target.id) return@LaunchedEffect
        lastOpenedTargetId = target.id
        openMaps(target)
    }

    val presentation = when {
        target == null && pending.isEmpty() -> NavigationPresentationState(statusMessage = null, statusDetail = null)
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
            statusDetail = "Ao chegar, volte aqui e toque em Registrar atendimento.",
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
            pendingStopCount = pending.size,
            onNextStop = onNextStop,
            onShowPendingStops = onShowPendingStops,
            onStopNavigation = onStopNavigation,
            onRetry = { target?.let(openMaps) },
            onBottomPanelHeightChange = {},
            modifier = Modifier.fillMaxSize(),
            retryLabel = "Abrir Maps",
            // O tempo e a distancia restantes ficam no Google Maps.
            showMetrics = false,
            onCheckIn = (openCustomer ?: target)?.let { customer -> { onStopMarkerClick(customer) } },
            checkInLabel = if (openCustomer != null) CONTINUE_ATTENDANCE_LABEL else REGISTER_ATTENDANCE_LABEL,
            skipsCurrentStop = !state.currentTargetHasOutcome()
        )
    }
}

/**
 * Navegacao sem a chave do Google. Nao abre o mapa nem o Navigation SDK: mostra
 * o aviso, a parada atual com a distancia em linha reta, a ordem da rota e o
 * atalho para o app Google Maps. A chegada e conferida pelo GPS (150 m) e muda o
 * aviso, mas nao trava nada: com GPS ruim ou endereco errado o vendedor ainda
 * abre a ficha de qualquer parada, que mostra a distancia medida.
 */
@Composable
internal fun NoKeyNavigationExperience(
    state: VisitUiState,
    modifier: Modifier,
    onStopNavigation: () -> Unit,
    onNextStop: () -> Unit,
    onShowPendingStops: () -> Unit,
    onStopMarkerClick: (Customer) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val target = state.optimizedStops
        .firstOrNull { it.customer.id == state.navigationTargetCustomerId }
        ?.customer
    var openFailed by rememberSaveable { mutableStateOf(false) }
    var bottomPanelPx by remember { mutableIntStateOf(0) }
    val here = state.currentLocation
    val distanceToTarget = if (target != null && here != null) {
        StraightLine.meters(here, target.navigationCoordinate)
    } else {
        null
    }
    val arrival = ArrivalPolicy.evaluate(distanceToTarget, state.currentLocationAccuracyMeters?.toDouble())
    val arrived = target != null && arrival is ArrivalCheck.Inside
    val pending = state.pendingStops()
    val openCustomer = state.openAttendanceCustomer()

    val presentation = when {
        openFailed -> NavigationPresentationState(
            statusMessage = "Não foi possível abrir o Google Maps",
            statusDetail = "Instale ou atualize o Google Maps e tente de novo.",
            canRetry = target != null
        )
        arrived -> NavigationPresentationState(
            statusMessage = "Você chegou a ${target?.name}",
            statusDetail = "Faça o check-in quando estiver com o cliente."
        )
        target == null && pending.isEmpty() -> NavigationPresentationState(statusMessage = null, statusDetail = null)
        else -> NavigationPresentationState(
            statusMessage = NavigationMode.NO_KEY_MESSAGE,
            statusDetail = "Siga a ordem da rota. As distâncias são em linha reta.",
            canRetry = target != null
        )
    }

    Box(modifier = modifier.background(MinumColors.Page)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = MinumSpacing.ScreenHorizontal,
                end = MinumSpacing.ScreenHorizontal,
                top = NoKeyBannerSpace,
                bottom = with(density) { bottomPanelPx.toDp() } + MinumSpacing.Lg
            ),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
        ) {
            if (pending.isNotEmpty()) item {
                Text("Ordem da rota", style = MinumTextStyles.SectionTitle, color = MinumColors.Dark)
                Text(
                    "Toque em um cliente para registrar o atendimento.",
                    style = MinumTextStyles.Help,
                    color = MinumColors.TextSecondary
                )
            }
            itemsIndexed(pending, key = { _, stop -> stop.customer.id }) { index, stop ->
                val from = if (index == 0) here else pending[index - 1].customer.navigationCoordinate
                val leg = from?.let { StraightLine.meters(it, stop.customer.navigationCoordinate) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MinumSizes.TouchTarget)
                        .clip(RoundedCornerShape(MinumRadii.Control))
                        .clickable(role = Role.Button) { onStopMarkerClick(stop.customer) },
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MinumStopBadge(
                        order = index + 1,
                        role = if (stop.customer.id == target?.id) MinumStopRole.Start else MinumStopRole.Neutral
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stop.customer.name, style = MinumTextStyles.CardTitle, color = MinumColors.Dark)
                        Text(
                            text = leg?.let(StraightLine::label) ?: "Aguardando o GPS",
                            style = MinumTextStyles.Help,
                            color = MinumColors.TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MinumColors.SecondaryContent
                    )
                }
            }
        }

        NavigationGuidanceOverlay(
            presentation = presentation,
            destinationName = target?.name,
            pendingStopCount = pending.size,
            onNextStop = onNextStop,
            onShowPendingStops = onShowPendingStops,
            onStopNavigation = onStopNavigation,
            onRetry = { target?.let { openFailed = !ExternalIntents.navigate(context, it.navigationCoordinate) } },
            onBottomPanelHeightChange = { bottomPanelPx = it },
            modifier = Modifier.fillMaxSize(),
            retryLabel = "Abrir no Google Maps",
            showMetrics = false,
            straightLineLabel = when {
                target == null -> null
                distanceToTarget != null -> StraightLine.label(distanceToTarget)
                else -> "Aguardando o GPS para medir a distância"
            },
            onCheckIn = (openCustomer ?: target)?.let { customer -> { onStopMarkerClick(customer) } },
            checkInLabel = when {
                openCustomer != null -> CONTINUE_ATTENDANCE_LABEL
                arrived -> CHECK_IN_LABEL
                else -> REGISTER_ATTENDANCE_LABEL
            },
            skipsCurrentStop = !state.currentTargetHasOutcome()
        )
    }
}

/** Espaco do aviso do topo (ate 3 linhas, detalhe e o botao do Maps) sobre a lista. */
private val NoKeyBannerSpace = 224.dp
