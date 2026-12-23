@file:OptIn(ExperimentalMaterial3Api::class)

package com.xateenergia.vendedoresminum.presentation.screens.visit

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.domain.model.VisitAttendanceStatus
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.EmptyState
import com.xateenergia.vendedoresminum.presentation.components.MinumBottomSheet
import com.xateenergia.vendedoresminum.presentation.components.MinumBusyBar
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonSize
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonVariant
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumCardHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumEyebrow
import com.xateenergia.vendedoresminum.presentation.components.MinumFilterRow
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiCard
import com.xateenergia.vendedoresminum.presentation.components.MinumKpiRow
import com.xateenergia.vendedoresminum.presentation.components.MinumMissingValue
import com.xateenergia.vendedoresminum.presentation.components.MinumOrderRow
import com.xateenergia.vendedoresminum.presentation.components.MinumOutlineIconButton
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumPill
import com.xateenergia.vendedoresminum.presentation.components.MinumRowDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumSectionTitle
import com.xateenergia.vendedoresminum.presentation.components.MinumSegmented
import com.xateenergia.vendedoresminum.presentation.components.MinumStatusPill
import com.xateenergia.vendedoresminum.presentation.components.MinumStopBadge
import com.xateenergia.vendedoresminum.presentation.components.MinumStopLimitPill
import com.xateenergia.vendedoresminum.presentation.components.MinumStopRole
import com.xateenergia.vendedoresminum.presentation.components.MinumTextButton
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.components.NearbyCustomerCard
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumValueTone
import com.xateenergia.vendedoresminum.presentation.utils.ExternalIntents
import com.xateenergia.vendedoresminum.presentation.vocabulary.MinumFormat
import com.xateenergia.vendedoresminum.presentation.vocabulary.RouteVocabulary
import com.xateenergia.vendedoresminum.presentation.vocabulary.StatusLabel
import com.xateenergia.vendedoresminum.shared.navigation.NavigationMode
import com.xateenergia.vendedoresminum.shared.navigation.StraightLine
import java.text.SimpleDateFormat
import java.util.Date

private val RADIUS_OPTIONS_KM = listOf(1.0, 2.0, 5.0, 10.0, 20.0)
private const val ROUTE_INSTRUCTIONS_PREVIEW = 4

@Composable
fun VisitMapScreen(
    onBack: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    onNavigateToHistory: () -> Unit,
    sharedRouteId: String? = null,
    viewModel: VisitPlanningViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showCustomerPicker by remember { mutableStateOf(false) }
    val navigationMode = remember(context) { navigationModeFromConfig(context) }
    var showSkipDialog by rememberSaveable { mutableStateOf(false) }
    var locationDenied by rememberSaveable { mutableStateOf(false) }
    // "Minha posicao" pediu a permissao: ao conceder, ja usa a posicao, sem um segundo toque.
    var useLocationWhenGranted by rememberSaveable { mutableStateOf(false) }
    // Sem desfecho na parada atual, "Proxima" vira "pular" e pede o motivo.
    val onNextStop = {
        if (state.currentTargetHasOutcome()) viewModel.navigateToNextStop() else showSkipDialog = true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Pedido interrompido (ex.: a tela girou): nao e uma recusa.
        if (permissions.isEmpty()) return@rememberLauncherForActivityResult
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationDenied = !granted
        when {
            granted && useLocationWhenGranted -> viewModel.useCurrentLocation()
            granted -> viewModel.startLocationTracking()
            // Na abertura da rota compartilhada a propria tela explica a recusa.
            sharedRouteId == null || state.isNavigationActive -> viewModel.onLocationPermissionDenied()
        }
        useLocationWhenGranted = false
    }

    val requestCurrentLocation = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.useCurrentLocation()
        } else {
            useLocationWhenGranted = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // A rota compartilhada nao usa a localizacao como nova origem do planejador.
    // Ela so precisa iniciar o rastreamento para abrir a navegacao oficial.
    val requestSharedRouteLocation = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.startLocationTracking()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(state.shouldNavigateToHistory) {
        if (!state.shouldNavigateToHistory) return@LaunchedEffect
        viewModel.consumeHistoryNavigation()
        onNavigateToHistory()
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.startLocationTracking()
        }
    }

    LaunchedEffect(sharedRouteId) {
        sharedRouteId?.let { routeId ->
            requestSharedRouteLocation()
            viewModel.loadSharedRoute(routeId)
        }
    }

    // A navegacao guiada depende da permissao para receber o GPS em tempo real.
    // Pedimos novamente ao entrar nesse modo, pois o vendedor pode ter planejado a rota
    // sem antes tocar no botao de localizar a propria posicao.
    LaunchedEffect(state.isNavigationActive) {
        if (!state.isNavigationActive) return@LaunchedEffect

        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.startLocationTracking()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    if (state.isNavigationActive) {
        Box(modifier = Modifier.fillMaxSize()) {
            val targetName = state.optimizedStops
                .firstOrNull { it.customer.id == state.navigationTargetCustomerId }
                ?.customer?.name
            if (state.isRoutePaused) PausedRoutePanel(
                nextStopName = targetName,
                pendingStopCount = state.pendingStops().size,
                onResume = viewModel::resumeRoute,
                onStopNavigation = viewModel::requestNavigationFinish
            ) else when (navigationMode) {
                NavigationMode.IN_APP -> GoogleNavigationExperience(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                    onStopNavigation = viewModel::requestNavigationFinish,
                    onNextStop = onNextStop,
                    onShowPendingStops = viewModel::showPendingStops,
                    onStopMarkerClick = viewModel::openAttendance
                )
                NavigationMode.MAPS_APP -> MapsAppNavigationExperience(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                    onStopNavigation = viewModel::requestNavigationFinish,
                    onNextStop = onNextStop,
                    onShowPendingStops = viewModel::showPendingStops,
                    onStopMarkerClick = viewModel::openAttendance
                )
                NavigationMode.NO_KEY -> NoKeyNavigationExperience(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                    onStopNavigation = viewModel::requestNavigationFinish,
                    onNextStop = onNextStop,
                    onShowPendingStops = viewModel::showPendingStops,
                    onStopMarkerClick = viewModel::openAttendance
                )
            }
            val attendanceCustomer = state.attendanceCustomerId?.let { customerId ->
                state.optimizedStops.firstOrNull { it.customer.id == customerId }?.customer
                    ?: state.nearbyCustomers.firstOrNull { it.customer.id == customerId }?.customer
            }
            // As gavetas abrem por cima da tela: com uma aberta, o aviso aparece dentro dela.
            val sheetOpen = state.showIncompleteRouteDialog || state.showPendingStopsSheet ||
                (showSkipDialog && targetName != null) ||
                (attendanceCustomer != null && state.attendancePanelMode != AttendancePanelMode.HIDDEN)
            if (!sheetOpen) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                )
            }
            if (attendanceCustomer != null && state.attendancePanelMode != AttendancePanelMode.HIDDEN) {
                VisitAttendanceSheet(
                    mode = state.attendancePanelMode,
                    customer = attendanceCustomer,
                    attendances = state.attendanceHistoryByCustomer[attendanceCustomer.id].orEmpty(),
                    activeAttendance = state.activeAttendance?.takeIf { it.customerId == attendanceCustomer.id },
                    currentLocation = state.currentLocation,
                    isSaving = state.isSavingAttendance,
                    onDismiss = viewModel::closeAttendancePanel,
                    onStartCheckIn = { viewModel.startCustomerCheckIn(attendanceCustomer) },
                    onNewCheckIn = { viewModel.startCustomerCheckIn(attendanceCustomer) },
                    onCall = { ExternalIntents.dial(context, attendanceCustomer.phone) },
                    draftFeedback = state.attendanceDraft,
                    photos = state.attendancePhotos,
                    onDraftChange = { text -> viewModel.onAttendanceDraftChange(attendanceCustomer, text) },
                    onPhotoCaptured = { path -> viewModel.addAttendancePhoto(attendanceCustomer, path) },
                    onRemovePhoto = viewModel::removeAttendancePhoto,
                    onCompleteVisit = { completion -> viewModel.completeVisit(attendanceCustomer, completion) },
                    onMarkAbsent = { reason, note -> viewModel.markAbsent(attendanceCustomer, reason, note) },
                    snackbarHostState = snackbarHostState
                )
            }
            if (showSkipDialog && targetName != null) {
                SkipStopSheet(
                    stopName = targetName,
                    onDismiss = { showSkipDialog = false },
                    onSkip = { reason, note ->
                        showSkipDialog = false
                        viewModel.skipCurrentStop(reason, note)
                    },
                    onPause = {
                        showSkipDialog = false
                        viewModel.pauseRoute()
                    }
                )
            }
            if (state.showIncompleteRouteDialog) {
                IncompleteRouteSheet(
                    completedStops = state.completedStopCount(),
                    totalStops = state.optimizedStops.size,
                    isSaving = state.isFinishingNavigation,
                    onDismiss = viewModel::dismissIncompleteRouteDialog,
                    onConfirm = viewModel::finishNavigationAsNotCompleted,
                    snackbarHostState = snackbarHostState
                )
            }
            if (state.showPendingStopsSheet) {
                PendingStopsSheet(
                    state = state,
                    onDismiss = viewModel::dismissPendingStops,
                    onNavigateToStop = viewModel::navigateToPendingStop,
                    onPauseRoute = {
                        viewModel.dismissPendingStops()
                        viewModel.pauseRoute()
                    },
                    snackbarHostState = snackbarHostState
                )
            }
        }
        return
    }

    // Uma rota recebida da agenda nunca deve cair no criador de rota. Enquanto
    // o GPS e o Navigation SDK sao preparados, mantemos um estado de passagem claro.
    if (sharedRouteId != null) {
        SharedRouteLaunchingScreen(
            routeName = state.sharedRouteName,
            hasLoadedRoute = state.activeSharedRouteId == sharedRouteId,
            hasLocation = state.currentLocation != null,
            isLoading = state.isRouteLoading,
            message = state.message,
            locationDenied = locationDenied,
            onOpenAppSettings = { ExternalIntents.openAppSettings(context) },
            onBack = onBack,
            onRequestLocation = requestSharedRouteLocation,
            onRetry = {
                requestSharedRouteLocation()
                viewModel.loadSharedRoute(sharedRouteId)
            },
            onStartNow = viewModel::startNavigation
        )
        return
    }

    AppScaffold(title = "Criar rota", onBack = onBack) { padding ->
        BottomSheetScaffold(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            sheetPeekHeight = MinumSizes.SheetPeekHeight,
            sheetShape = RoundedCornerShape(topStart = MinumRadii.Sheet, topEnd = MinumRadii.Sheet),
            sheetContainerColor = MinumColors.Surface,
            sheetContentColor = MinumColors.Text,
            sheetTonalElevation = MinumSizes.NoElevation,
            sheetShadowElevation = MinumSizes.SheetShadow,
            sheetDragHandle = { BottomSheetDefaults.DragHandle(color = MinumColors.InputBorder) },
            sheetContent = {
                RouteBottomSheetContent(
                    state = state,
                    onLatitudeChange = viewModel::setManualLatitude,
                    onLongitudeChange = viewModel::setManualLongitude,
                    onApplyCoordinate = viewModel::applyManualCoordinate,
                    onUseCurrentLocation = requestCurrentLocation,
                    onPickCustomer = { showCustomerPicker = true },
                    onRadiusChange = viewModel::setRadiusKm,
                    onSegmentChange = viewModel::setSegment,
                    onCityChange = viewModel::setCity,
                    onStateChange = viewModel::setState,
                    onStatusChange = viewModel::setStatus,
                    onOnlyWithPhoneChange = viewModel::setOnlyWithPhone,
                    onOnlyActiveChange = viewModel::setOnlyActive,
                    onSelectAll = viewModel::selectAllNearby,
                    onClearSelection = viewModel::clearSelection,
                    onOptimize = viewModel::optimizeRoute,
                    onSaveAndStart = viewModel::saveRoute,
                    onCustomerSelected = viewModel::toggleCustomerSelection,
                    onCustomerClick = onCustomerClick,
                    onCallClick = { phone -> ExternalIntents.dial(context, phone) }
                )
            },
            containerColor = MinumColors.Page
        ) { _ ->
            VisitMap(
                state = state,
                modifier = Modifier.fillMaxSize(),
                onMapClick = viewModel::setMapSelectedOrigin,
                onMarkerClick = onCustomerClick
            )
        }
    }

    if (showCustomerPicker) {
        CustomerPickerDialog(
            query = state.customerSearchQuery,
            customers = state.customerSuggestions,
            onQueryChange = viewModel::setCustomerSearchQuery,
            onDismiss = { showCustomerPicker = false },
            onSelect = { customer ->
                viewModel.selectCustomerAsOrigin(customer)
                showCustomerPicker = false
            }
        )
    }
}

/**
 * Lista operacional para retomar um cliente adiado ou uma tentativa marcada
 * como nao visitada. O historico de tentativas permanece associado a cada
 * parada, por isso o vendedor pode fazer um novo check-in sem perder o primeiro.
 */
@Composable
internal fun PendingStopsSheet(
    state: VisitUiState,
    onDismiss: () -> Unit,
    onNavigateToStop: (Long) -> Unit,
    onPauseRoute: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null
) {
    val pendingStops = state.pendingStops()
    // Fila de envio: o vendedor ve o que ja saiu do aparelho e o que ainda espera internet.
    val syncSummary = state.stopSyncStates.values
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedBy { it.key.ordinal }
        .joinToString(" · ") { (syncState, count) -> "${syncState.label}: $count" }

    MinumBottomSheet(
        eyebrow = "Navegação",
        title = "Pendências da rota",
        subtitle = "Escolha a parada para a qual deseja navegar. Nenhum atendimento será apagado.",
        onDismiss = onDismiss,
        snackbarHostState = snackbarHostState,
        headerTrailing = {
            MinumPill(text = MinumFormat.integer(pendingStops.size), tone = MinumTone.Mint, small = true, dot = false)
        }
    ) {
        if (syncSummary.isNotEmpty()) {
            Text(text = syncSummary, style = MinumTextStyles.Help, color = MinumColors.TextSecondary)
        }
        if (pendingStops.isEmpty()) {
            MinumCallout(tone = MinumCalloutTone.Success, text = "Todas as paradas já receberam atendimento.")
        }
        pendingStops.forEach { stop ->
            val customer = stop.customer
            val visitStatus = state.stopVisitStatuses[customer.id]
            val attemptCount = state.attendanceHistoryByCustomer[customer.id].orEmpty().size
            val isCurrentTarget = customer.id == state.navigationTargetCustomerId
            val status = when {
                isCurrentTarget -> StatusLabel("Destino atual", MinumTone.Mint)
                visitStatus == "not_visited" -> StatusLabel("Retorno necessário", MinumTone.Bad)
                customer.id in state.deferredNavigationCustomerIds -> StatusLabel("Adiado para depois", MinumTone.Info)
                else -> StatusLabel("Aguardando atendimento", MinumTone.Neutral)
            }

            MinumCard(modifier = Modifier.fillMaxWidth(), selected = isCurrentTarget) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
                        Text(
                            text = customer.name,
                            style = MinumTextStyles.RowName,
                            color = MinumColors.Text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(customer.city, customer.state)
                                .joinToString(" - ")
                                .ifBlank { customer.address.orEmpty() },
                            style = MinumTextStyles.RowSub,
                            color = MinumColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MinumStatusPill(status = status, small = true)
                }
                if (attemptCount > 0) {
                    Text(
                        text = if (attemptCount == 1) "1 tentativa registrada" else "$attemptCount tentativas registradas",
                        style = MinumTextStyles.Help,
                        color = MinumColors.TextSecondary
                    )
                }
                MinumButton(
                    text = if (isCurrentTarget) "Navegando para esta parada" else "Navegar até aqui",
                    onClick = { onNavigateToStop(customer.id) },
                    enabled = !isCurrentTarget,
                    variant = MinumButtonVariant.Outline,
                    size = MinumButtonSize.Small,
                    icon = Icons.Default.Navigation,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (state.activeAttendance?.status != VisitAttendanceStatus.IN_PROGRESS) {
            MinumTextButton(text = "Pausar rota", onClick = onPauseRoute)
        }
    }
}

@Composable
internal fun RouteBottomSheetContent(
    state: VisitUiState,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onApplyCoordinate: () -> Unit,
    onUseCurrentLocation: () -> Unit,
    onPickCustomer: () -> Unit,
    onRadiusChange: (Double) -> Unit,
    onSegmentChange: (String?) -> Unit,
    onCityChange: (String?) -> Unit,
    onStateChange: (String?) -> Unit,
    onStatusChange: (String?) -> Unit,
    onOnlyWithPhoneChange: (Boolean) -> Unit,
    onOnlyActiveChange: (Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onOptimize: () -> Unit,
    onSaveAndStart: () -> Unit,
    onCustomerSelected: (Long) -> Unit,
    onCustomerClick: (Long) -> Unit,
    onCallClick: (String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinumSizes.SheetPeekHeight, max = MinumSizes.SheetMaxHeight),
        contentPadding = PaddingValues(
            start = MinumSpacing.ScreenHorizontal,
            end = MinumSpacing.ScreenHorizontal,
            bottom = MinumSpacing.Xl
        ),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
    ) {
        item {
            ResultHeader(
                state = state,
                onSelectAll = onSelectAll,
                onClearSelection = onClearSelection,
                onOptimize = onOptimize,
                onSaveAndStart = onSaveAndStart
            )
        }
        if (state.optimizedStops.isNotEmpty()) {
            item { RouteOrderPanel(state = state) }
        }
        item {
            ProspectPanel(
                state = state,
                onLatitudeChange = onLatitudeChange,
                onLongitudeChange = onLongitudeChange,
                onApplyCoordinate = onApplyCoordinate,
                onUseCurrentLocation = onUseCurrentLocation,
                onPickCustomer = onPickCustomer
            )
        }
        item {
            FilterPanel(
                state = state,
                onRadiusChange = onRadiusChange,
                onSegmentChange = onSegmentChange,
                onCityChange = onCityChange,
                onStateChange = onStateChange,
                onStatusChange = onStatusChange,
                onOnlyWithPhoneChange = onOnlyWithPhoneChange,
                onOnlyActiveChange = onOnlyActiveChange
            )
        }
        if (state.routeInstructions.isNotEmpty()) {
            item { RouteInstructionPanel(state = state) }
        }
        item {
            MinumSectionTitle(
                title = "Clientes no raio",
                help = "Toque em um cliente para consultar os dados ou marque para incluir na rota.",
                modifier = Modifier.padding(top = MinumSpacing.Sm),
                trailing = {
                    MinumPill(
                        text = "${MinumFormat.integer(state.selectedCustomerIds.size)} de ${MinumFormat.integer(state.nearbyCustomers.size)}",
                        tone = MinumTone.Neutral,
                        small = true,
                        dot = false
                    )
                }
            )
        }
        if (state.nearbyCustomers.isEmpty()) {
            item {
                EmptyState(
                    title = if (state.origin == null) "Defina o ponto de partida" else "Nenhum cliente no raio",
                    message = if (state.origin == null) {
                        "Use sua posição, um cliente, um toque no mapa ou coordenadas."
                    } else {
                        "Aumente o raio ou ajuste os filtros."
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            items(state.nearbyCustomers, key = { it.customer.id }) { item ->
                NearbyCustomerCard(
                    item = item,
                    isSelected = item.customer.id in state.selectedCustomerIds,
                    onSelectedChange = { onCustomerSelected(item.customer.id) },
                    onDetailsClick = { onCustomerClick(item.customer.id) },
                    onCallClick = { onCallClick(item.customer.phone) },
                    onNavigateClick = {},
                    showNavigateButton = false
                )
            }
        }
    }
}

/**
 * `.mn-orderlist` do Criar rota: ordem calculada das paradas. O inicio e o ponto
 * de partida no mapa; aqui a ultima parada recebe o marcador de destino.
 */
@Composable
private fun RouteOrderPanel(state: VisitUiState) {
    val stops = state.optimizedStops
    PlannerSection(
        title = "Ordem das paradas",
        help = "Sequência otimizada a partir de ${state.originLabel}.",
        trailing = { MinumStopLimitPill(count = stops.size, small = true) }
    ) {
        stops.forEachIndexed { index, stop ->
            MinumOrderRow(
                order = index + 1,
                title = stop.customer.name,
                subtitle = listOfNotNull(
                    MinumFormat.distance(stop.distanceMeters) + " do início",
                    stop.customer.city
                ).joinToString(" · "),
                role = if (index == stops.lastIndex) MinumStopRole.End else MinumStopRole.Middle
            )
        }
    }
}

@Composable
private fun RouteInstructionPanel(state: VisitUiState) {
    PlannerSection(
        title = "Trajeto calculado",
        help = "Confira os primeiros movimentos antes de iniciar."
    ) {
        state.routeInstructions.take(ROUTE_INSTRUCTIONS_PREVIEW).forEachIndexed { index, instruction ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MinumStopBadge(order = index + 1)
                Text(
                    text = instruction.text,
                    style = MinumTextStyles.RowSub,
                    color = MinumColors.Text,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProspectPanel(
    state: VisitUiState,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onApplyCoordinate: () -> Unit,
    onUseCurrentLocation: () -> Unit,
    onPickCustomer: () -> Unit
) {
    PlannerSection(
        title = "Ponto de partida",
        help = "Defina onde a rota deve começar."
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(MinumRadii.Control),
            color = MinumColors.TileBackground
        ) {
            Row(
                modifier = Modifier.padding(MinumSpacing.Md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = if (state.origin == null) MinumColors.TextDisabled else MinumColors.MapStart
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
                    Text(
                        text = if (state.origin == null) "Origem ainda não definida" else "Origem selecionada",
                        style = MinumTextStyles.MetricLabel,
                        color = MinumColors.TextSecondary
                    )
                    Text(
                        text = state.originLabel,
                        style = MinumTextStyles.RowName,
                        color = MinumColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Primeiro os caminhos de um toque; coordenadas digitadas sao a excecao.
        MinumButton(
            text = if (state.isLocating) "Localizando" else "Usar minha posição",
            onClick = onUseCurrentLocation,
            loading = state.isLocating,
            variant = MinumButtonVariant.Secondary,
            icon = Icons.Default.MyLocation,
            modifier = Modifier.fillMaxWidth()
        )
        MinumButton(
            text = "Escolher um cliente",
            onClick = onPickCustomer,
            variant = MinumButtonVariant.Secondary,
            icon = Icons.Default.Business,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Você também pode tocar no mapa para marcar o ponto de partida.",
            style = MinumTextStyles.Help,
            color = MinumColors.TextSecondary
        )

        PlannerFieldLabel("Ou digite as coordenadas")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
        ) {
            OutlinedTextField(
                value = state.manualLatitude,
                onValueChange = onLatitudeChange,
                label = { Text("Latitude") },
                singleLine = true,
                shape = RoundedCornerShape(MinumRadii.Control),
                colors = MinumTextFieldDefaults.colors(),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = state.manualLongitude,
                onValueChange = onLongitudeChange,
                label = { Text("Longitude") },
                singleLine = true,
                shape = RoundedCornerShape(MinumRadii.Control),
                colors = MinumTextFieldDefaults.colors(),
                modifier = Modifier.weight(1f)
            )
        }
        MinumButton(
            text = "Usar coordenadas",
            onClick = onApplyCoordinate,
            variant = MinumButtonVariant.Outline,
            icon = Icons.Default.LocationOn,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FilterPanel(
    state: VisitUiState,
    onRadiusChange: (Double) -> Unit,
    onSegmentChange: (String?) -> Unit,
    onCityChange: (String?) -> Unit,
    onStateChange: (String?) -> Unit,
    onStatusChange: (String?) -> Unit,
    onOnlyWithPhoneChange: (Boolean) -> Unit,
    onOnlyActiveChange: (Boolean) -> Unit
) {
    PlannerSection(
        title = "Encontrar clientes",
        help = "Ajuste o alcance e os filtros da visita."
    ) {
        PlannerFieldLabel("Raio de busca")
        MinumSegmented(
            options = RADIUS_OPTIONS_KM,
            selected = state.radiusKm,
            onSelect = onRadiusChange,
            label = { "${it.toInt()} km" },
            modifier = Modifier.fillMaxWidth()
        )

        PlannerFieldLabel("Refinar busca")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
        ) {
            FilterDropdown("Segmento", state.segment, state.filterOptions.segments, onSegmentChange, Modifier.weight(1f))
            FilterDropdown("Cidade", state.city, state.filterOptions.cities, onCityChange, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
        ) {
            FilterDropdown("Estado", state.stateUf, state.filterOptions.states, onStateChange, Modifier.weight(1f))
            FilterDropdown("Status", state.status, state.filterOptions.statuses, onStatusChange, Modifier.weight(1f))
        }

        MinumRowDivider()
        PlannerSwitchRow(
            label = "Somente clientes com telefone",
            checked = state.onlyWithPhone,
            onCheckedChange = onOnlyWithPhoneChange
        )
        PlannerSwitchRow(
            label = "Somente clientes ativos",
            checked = state.onlyActive,
            onCheckedChange = onOnlyActiveChange
        )
    }
}

/** Campo de selecao no estilo `.mn-select`: rotulo do filtro ou valor escolhido. */
@Composable
private fun FilterDropdown(
    label: String,
    selected: String?,
    options: List<String>,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val hasValue = selected != null
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinumSizes.TouchTarget),
            shape = RoundedCornerShape(MinumRadii.Control),
            color = if (hasValue) MinumColors.HoverTint else MinumColors.Surface,
            contentColor = MinumColors.Text,
            border = BorderStroke(MinumSizes.Border, if (hasValue) MinumColors.Primary else MinumColors.InputBorder)
        ) {
            Row(
                modifier = Modifier.padding(start = MinumSpacing.Md, end = MinumSpacing.Xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(vertical = MinumSpacing.Xs)) {
                    if (hasValue) {
                        Text(label, style = MinumTextStyles.PillSmall, color = MinumColors.TextSecondary)
                    }
                    Text(
                        text = selected ?: label,
                        style = MinumTextStyles.RowSub,
                        color = MinumColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MinumColors.TextSecondary
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Todos", style = MinumTextStyles.RowSub) },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, style = MinumTextStyles.RowSub) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PlannerSection(
    title: String,
    help: String,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    MinumCard(modifier = Modifier.fillMaxWidth()) {
        MinumCardHeader(title = title, help = help, trailing = trailing)
        content()
    }
}

@Composable
private fun PlannerFieldLabel(text: String) {
    Text(text = text, style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
}

@Composable
private fun PlannerSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinumSizes.TouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
    ) {
        Text(
            text = label,
            style = MinumTextStyles.RowSub,
            color = MinumColors.Text,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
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
}


/** Solicita um motivo antes de encerrar uma rota que ainda possui pendencias. */
@Composable
private fun IncompleteRouteSheet(
    completedStops: Int,
    totalStops: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    snackbarHostState: SnackbarHostState? = null
) {
    var reason by rememberSaveable { mutableStateOf("") }
    val isReasonValid = reason.trim().isNotBlank()

    MinumBottomSheet(
        eyebrow = "Encerrar navegação",
        title = "Encerrar rota não realizada",
        onDismiss = onDismiss,
        snackbarHostState = snackbarHostState,
        headerTrailing = { MinumStatusPill(RouteVocabulary.NotCompleted, small = true) }
    ) {
        MinumKpiRow {
            MinumKpiCard(
                label = "Com feedback",
                value = "${MinumFormat.integer(completedStops)}/${MinumFormat.integer(totalStops)}",
                tone = MinumValueTone.Good,
                progress = if (totalStops > 0) completedStops.toFloat() / totalStops else 0f,
                modifier = Modifier.weight(1f)
            )
            MinumKpiCard(
                label = "Pendentes",
                value = MinumFormat.integer((totalStops - completedStops).coerceAtLeast(0)),
                tone = MinumValueTone.Warn,
                modifier = Modifier.weight(1f)
            )
        }
        MinumCallout(
            tone = MinumCalloutTone.Warning,
            text = "Para encerrar agora, informe por que a rota não foi realizada por completo. O motivo será salvo no histórico."
        )
        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Motivo da não realização") },
            placeholder = { Text("Ex.: faltou tempo para concluir as visitas") },
            supportingText = { Text("Esse motivo será visível no histórico da rota.") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5,
            enabled = !isSaving,
            shape = RoundedCornerShape(MinumRadii.Control),
            colors = MinumTextFieldDefaults.colors()
        )
        Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
            MinumButton(
                text = if (isSaving) "Salvando..." else "Salvar como não realizada",
                onClick = { onConfirm(reason) },
                enabled = isReasonValid && !isSaving,
                loading = isSaving,
                variant = MinumButtonVariant.Danger,
                modifier = Modifier.fillMaxWidth()
            )
            MinumButton(
                text = "Continuar navegando",
                onClick = onDismiss,
                enabled = !isSaving,
                variant = MinumButtonVariant.Outline,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Estado exclusivo de entrada para uma rota enviada pelo backoffice. Assim o
 * vendedor recebe uma explicacao objetiva enquanto o GPS prepara a navegacao.
 */
@Composable
private fun SharedRouteLaunchingScreen(
    routeName: String?,
    hasLoadedRoute: Boolean,
    hasLocation: Boolean,
    isLoading: Boolean,
    message: String?,
    locationDenied: Boolean,
    onOpenAppSettings: () -> Unit,
    onBack: () -> Unit,
    onRequestLocation: () -> Unit,
    onRetry: () -> Unit,
    onStartNow: () -> Unit
) {
    val title = when {
        !hasLoadedRoute && isLoading -> "Carregando rota compartilhada"
        !hasLoadedRoute -> "Rota indisponível"
        !hasLocation -> "Preparando sua navegação"
        else -> "Rota pronta para iniciar"
    }
    val description = when {
        !hasLoadedRoute && isLoading -> "Estamos buscando as paradas definidas para você."
        !hasLoadedRoute -> message ?: "Não foi possível abrir esta rota agora. Tente novamente em instantes."
        !hasLocation && locationDenied ->
            "A localização está bloqueada. Abra os ajustes do celular, toque em Permissões > Localização, libere o acesso e volte aqui."
        !hasLocation -> "Permita a localização para posicionar você no mapa e iniciar a navegação pela rota correta."
        else -> "Seu GPS foi localizado. A navegação desta rota será aberta dentro do aplicativo."
    }
    val status = when {
        !hasLoadedRoute && isLoading -> StatusLabel("Carregando", MinumTone.Neutral)
        !hasLoadedRoute -> StatusLabel("Indisponível", MinumTone.Bad)
        !hasLocation -> StatusLabel("Aguardando GPS", MinumTone.Caution)
        else -> StatusLabel("Pronta", MinumTone.Good)
    }

    AppScaffold(title = "Rota compartilhada", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Xl),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg, Alignment.CenterVertically)
        ) {
            MinumCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
                        MinumEyebrow(routeName ?: "Sua rota de campo")
                        Text(
                            text = title,
                            style = MinumTextStyles.PageTitle,
                            color = MinumColors.Dark,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    MinumStatusPill(status = status)
                }
                if (isLoading) MinumBusyBar()
                Text(text = description, style = MinumTextStyles.PageLead, color = MinumColors.TextSecondary)

                when {
                    hasLoadedRoute && hasLocation -> MinumButton(
                        text = "Iniciar navegação",
                        onClick = onStartNow,
                        icon = Icons.Default.DirectionsCar,
                        modifier = Modifier.fillMaxWidth()
                    )

                    hasLoadedRoute -> MinumButton(
                        text = "Ativar localização",
                        onClick = onRequestLocation,
                        icon = Icons.Default.MyLocation,
                        modifier = Modifier.fillMaxWidth()
                    )

                    else -> MinumButton(
                        text = "Tentar novamente",
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (hasLoadedRoute && !hasLocation && locationDenied) {
                    MinumButton(
                        text = "Abrir ajustes do celular",
                        onClick = onOpenAppSettings,
                        variant = MinumButtonVariant.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                MinumButton(
                    text = "Voltar para Meu dia",
                    onClick = onBack,
                    variant = MinumButtonVariant.Outline,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

internal const val CHECK_IN_LABEL = "Fazer check-in"
internal const val REGISTER_ATTENDANCE_LABEL = "Registrar atendimento"
internal const val CONTINUE_ATTENDANCE_LABEL = "Continuar atendimento"

/**
 * Sobreposicao Compose que deixa a navegacao legivel com uma mao, sem cobrir
 * o mapa com controles nativos. A rota, as manobras e os recalculos ficam com
 * o Navigation SDK do Google; no topo aparece so um aviso quando nao ha guia.
 */
@Composable
internal fun NavigationGuidanceOverlay(
    presentation: NavigationPresentationState,
    destinationName: String?,
    pendingStopCount: Int,
    onNextStop: () -> Unit,
    onShowPendingStops: () -> Unit,
    onStopNavigation: () -> Unit,
    onRetry: () -> Unit,
    onBottomPanelHeightChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String = "Tentar de novo",
    showMetrics: Boolean = true,
    /** Sem a Routes API: distancia ate a parada, sempre dita "em linha reta". */
    straightLineLabel: String? = null,
    /** Abre a ficha da parada (check-in ou ausencia), sempre por toque do vendedor. */
    onCheckIn: (() -> Unit)? = null,
    checkInLabel: String = CHECK_IN_LABEL,
    /** A parada atual ainda nao tem desfecho: seguir em frente e pular, e o botao diz isso. */
    skipsCurrentStop: Boolean = false,
    /** Alternativa discreta: abre a parada no app Google Maps. */
    onOpenInMaps: (() -> Unit)? = null
) {
    val hasActiveDestination = !destinationName.isNullOrBlank()
    val hasAnotherStop = hasActiveDestination && pendingStopCount > 1
    val isRouteDone = !hasActiveDestination && pendingStopCount == 0
    val distanceLabel = presentation.remainingDistanceMeters?.let(::formatDistance)
        ?: if (presentation.isRouteReady) "Calculando" else MinumMissingValue
    val durationLabel = presentation.remainingDurationSeconds?.let(::formatDuration)
        ?: if (presentation.isRouteReady) "Calculando" else MinumMissingValue
    val etaLabel = presentation.remainingDurationSeconds?.let(::formatEta) ?: MinumMissingValue

    Box(modifier = modifier) {
        // Aviso do topo: fundo escuro da marca para leitura rapida sobre o mapa.
        // Com a guia ativa ele some e o cabecalho do Google mostra as manobras.
        val statusMessage = presentation.statusMessage
        if (statusMessage != null) Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Sm)
                .fillMaxWidth(),
            shape = RoundedCornerShape(MinumRadii.Card),
            color = MinumColors.Sidebar,
            contentColor = MinumColors.OnPrimary,
            shadowElevation = MinumSizes.OverlayShadow
        ) {
            Row(
                modifier = Modifier
                    .padding(MinumSpacing.Md)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
            ) {
                Box(
                    modifier = Modifier
                        .size(MinumSizes.LogoMedium)
                        .clip(RoundedCornerShape(MinumRadii.Control))
                        .background(MinumColors.Dark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = null,
                        tint = MinumColors.Accent,
                        modifier = Modifier.size(MinumSizes.IconNavigation)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
                ) {
                    MinumEyebrow("Navegação", color = MinumColors.OnDark)
                    Text(
                        text = statusMessage,
                        style = MinumTextStyles.SheetTitle,
                        color = MinumColors.OnPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    presentation.statusDetail?.let { detail ->
                        Text(
                            text = detail,
                            style = MinumTextStyles.Help,
                            color = MinumColors.OnDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Abaixo do texto, para o aviso caber inteiro em 360 dp.
                    if (presentation.canRetry) {
                        MinumButton(
                            text = retryLabel,
                            onClick = onRetry,
                            variant = MinumButtonVariant.Secondary,
                            size = MinumButtonSize.Small
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { coordinates ->
                    // Altura ocupada do painel ate a borda de baixo, para o mapa reservar esse espaco.
                    onBottomPanelHeightChange(
                        (coordinates.parentLayoutCoordinates?.size?.height ?: 0) -
                            coordinates.positionInParent().y.toInt()
                    )
                }
                .navigationBarsPadding()
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Md)
                .fillMaxWidth(),
            shape = RoundedCornerShape(MinumRadii.Card),
            color = MinumColors.Surface,
            contentColor = MinumColors.Text,
            shadowElevation = MinumSizes.SheetShadow
        ) {
            Column(
                modifier = Modifier.padding(MinumSpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
                        MinumEyebrow(if (isRouteDone) "Rota" else "Próxima parada")
                        Text(
                            text = when {
                                isRouteDone -> "Todas as paradas foram visitadas"
                                else -> destinationName ?: "Escolha uma pendência para continuar"
                            },
                            style = MinumTextStyles.CardTitle,
                            color = MinumColors.Dark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pendingStopCount > 0) {
                        MinumPill(
                            text = if (pendingStopCount == 1) "1 pendente" else "$pendingStopCount pendentes",
                            tone = MinumTone.Mint,
                            small = true
                        )
                    }
                }

                straightLineLabel?.let { label ->
                    Text(text = label, style = MinumTextStyles.Help, color = MinumColors.TextSecondary)
                }

                if (onCheckIn != null) {
                    MinumButton(
                        text = checkInLabel,
                        onClick = onCheckIn,
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (showMetrics && hasActiveDestination) {
                MinumDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavigationMetric(label = "Restam", value = distanceLabel, modifier = Modifier.weight(1f))
                    VerticalDivider(color = MinumColors.CardBorder)
                    NavigationMetric(label = "Tempo", value = durationLabel, modifier = Modifier.weight(1f))
                    VerticalDivider(color = MinumColors.CardBorder)
                    NavigationMetric(label = "Chegada", value = etaLabel, modifier = Modifier.weight(1f))
                }
                }

                when {
                    isRouteDone -> MinumButton(
                        text = "Concluir rota",
                        onClick = onStopNavigation,
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )

                    hasAnotherStop -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
                    ) {
                        // Sem icone: em 360 dp o texto cabe inteiro.
                        MinumButton(
                            text = "Pendências",
                            onClick = onShowPendingStops,
                            variant = MinumButtonVariant.Outline,
                            modifier = Modifier.weight(1f)
                        )
                        MinumButton(
                            text = if (skipsCurrentStop) "Pular" else "Próxima",
                            onClick = onNextStop,
                            variant = if (skipsCurrentStop) MinumButtonVariant.Outline else MinumButtonVariant.Primary,
                            icon = if (skipsCurrentStop) null else Icons.Default.Navigation,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Uma pendencia so: "Proxima" abriria a mesma lista.
                    else -> MinumButton(
                        text = if (hasActiveDestination) "Pendências" else "Escolher parada",
                        onClick = onShowPendingStops,
                        variant = if (hasActiveDestination) MinumButtonVariant.Outline else MinumButtonVariant.Primary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!isRouteDone) Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MinumTextButton(
                        text = "Encerrar navegação",
                        onClick = onStopNavigation,
                        danger = true
                    )
                    if (onOpenInMaps != null && hasActiveDestination) {
                        MinumTextButton(text = "Abrir no Google Maps", onClick = onOpenInMaps)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
    ) {
        Text(
            text = label,
            style = MinumTextStyles.MetricLabel,
            color = MinumColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MinumTextStyles.MetricValue,
            color = MinumColors.Dark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Cabecalho da gaveta do Criar rota: resumo, limite de 24 paradas e acoes. */
@Composable
private fun ResultHeader(
    state: VisitUiState,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onOptimize: () -> Unit,
    onSaveAndStart: () -> Unit
) {
    val routeDistance = state.roadRouteDistanceMeters
    val routeDuration = state.roadRouteDurationSeconds
    val selectedCount = state.selectedCustomerIds.size
    val overStopLimit = RouteVocabulary.isOverStopLimit(selectedCount)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = MinumSpacing.Xs),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
    ) {
        MinumPageHeader(
            eyebrow = "Planejamento",
            title = "Criar rota",
            lead = if (state.origin == null) {
                "Defina o ponto de partida e escolha os clientes da rota."
            } else {
                "Selecione os clientes e confirme o melhor trajeto."
            },
            trailing = { MinumStopLimitPill(count = selectedCount, prefix = "Paradas") }
        )
        if (state.isSearching || state.isRouteLoading) {
            MinumBusyBar()
        }
        // Sem ponto de partida nao ha o que medir, selecionar nem salvar: o proximo passo vem logo abaixo.
        if (state.origin == null) return@Column

        MinumKpiRow {
            val straightLine = state.straightLineDistanceMeters.takeIf { routeDistance == null }
            MinumKpiCard(
                label = if (straightLine != null) "Distância em linha reta" else "Distância",
                value = routeDistance?.let(::formatDistance)
                    ?: straightLine?.let(StraightLine::formatDistance)
                    ?: MinumMissingValue,
                modifier = Modifier.weight(1f)
            )
            MinumKpiCard(
                label = "Tempo estimado",
                value = routeDuration?.let(::formatDuration) ?: MinumMissingValue,
                modifier = Modifier.weight(1f)
            )
        }

        if (overStopLimit) {
            MinumCallout(
                tone = MinumCalloutTone.Warning,
                title = "Acima do limite de ${RouteVocabulary.MAX_STOPS} paradas",
                text = "O backoffice aceita até ${RouteVocabulary.MAX_STOPS} paradas por rota. " +
                    "Desmarque ${selectedCount - RouteVocabulary.MAX_STOPS} cliente(s) para manter a rota compatível."
            )
        }

        MinumFilterRow(contentPadding = PaddingValues(MinumSpacing.None)) {
            MinumButton(
                text = "Selecionar todos",
                onClick = onSelectAll,
                variant = MinumButtonVariant.Outline,
                size = MinumButtonSize.Small,
                icon = Icons.Default.SelectAll
            )
            MinumButton(
                text = "Limpar seleção",
                onClick = onClearSelection,
                variant = MinumButtonVariant.Outline,
                size = MinumButtonSize.Small
            )
            MinumButton(
                text = "Otimizar ordem",
                onClick = onOptimize,
                enabled = selectedCount > 1,
                variant = MinumButtonVariant.Outline,
                size = MinumButtonSize.Small,
                icon = Icons.Default.Route
            )
        }

        // Um botao so: salvar ja abre a navegacao, e navegar sem salvar deixava
        // o check-in sem rota onde ser gravado.
        MinumButton(
            text = if (state.isSaving) "Salvando rota" else "Salvar e iniciar navegação",
            onClick = onSaveAndStart,
            enabled = selectedCount > 0,
            loading = state.isSaving,
            icon = Icons.Default.Navigation,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun formatDistance(meters: Double): String = MinumFormat.distance(meters)

private fun formatDuration(seconds: Double): String = MinumFormat.duration(seconds)

private fun formatEta(seconds: Double): String {
    val finishAt = Date(System.currentTimeMillis() + (seconds * 1000).toLong())
    return SimpleDateFormat("HH:mm", MinumFormat.PtBr).format(finishAt)
}

@Composable
private fun CustomerPickerDialog(
    query: String,
    customers: List<Customer>,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (Customer) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MinumColors.Surface,
        title = { Text("Começar a rota em qual cliente?", style = MinumTextStyles.SheetTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Buscar cliente") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(MinumRadii.Control),
                    colors = MinumTextFieldDefaults.colors(),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = MinumSizes.DialogListMaxHeight)) {
                    items(customers, key = { it.id }) { customer ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = MinumSizes.TouchTarget)
                                .clickable(role = Role.Button) { onSelect(customer) }
                                .padding(vertical = MinumSpacing.Sm),
                            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
                        ) {
                            Text(customer.name, style = MinumTextStyles.RowName, color = MinumColors.Text)
                            if (customer.fullAddress.isNotBlank()) {
                                Text(
                                    text = customer.fullAddress,
                                    style = MinumTextStyles.RowSub,
                                    color = MinumColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        MinumRowDivider()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            MinumTextButton(text = "Fechar", onClick = onDismiss)
        }
    )
}
