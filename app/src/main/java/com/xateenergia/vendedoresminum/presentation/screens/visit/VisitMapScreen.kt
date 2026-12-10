@file:OptIn(ExperimentalMaterial3Api::class)

package com.xateenergia.vendedoresminum.presentation.screens.visit

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mapbox.api.directions.v5.models.RouteOptions
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.ImageHolder
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.generated.CircleAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardSatelliteStyle
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.LocationPuck2D
import com.mapbox.maps.plugin.animation.camera
import com.mapbox.maps.plugin.annotation.annotations
import com.mapbox.maps.plugin.annotation.generated.CircleAnnotationManager
import com.mapbox.maps.plugin.annotation.generated.CircleAnnotationOptions
import com.mapbox.maps.plugin.annotation.generated.createCircleAnnotationManager
import com.mapbox.maps.plugin.locationcomponent.location
import com.mapbox.navigation.base.ExperimentalPreviewMapboxNavigationAPI
import com.mapbox.navigation.base.extensions.applyDefaultNavigationOptions
import com.mapbox.navigation.base.extensions.applyLanguageAndVoiceUnitOptions
import com.mapbox.navigation.base.route.NavigationRoute
import com.mapbox.navigation.base.route.NavigationRouterCallback
import com.mapbox.navigation.base.route.RouterFailure
import com.mapbox.navigation.base.trip.model.RouteProgress
import com.mapbox.navigation.core.MapboxNavigation
import com.mapbox.navigation.core.directions.session.RoutesObserver
import com.mapbox.navigation.core.lifecycle.MapboxNavigationApp
import com.mapbox.navigation.core.lifecycle.MapboxNavigationObserver
import com.mapbox.navigation.core.trip.session.LocationMatcherResult
import com.mapbox.navigation.core.trip.session.LocationObserver
import com.mapbox.navigation.core.trip.session.RouteProgressObserver
import com.mapbox.navigation.ui.maps.camera.NavigationCamera
import com.mapbox.navigation.ui.maps.camera.data.MapboxNavigationViewportDataSource
import com.mapbox.navigation.ui.maps.location.NavigationLocationProvider
import com.mapbox.navigation.ui.maps.route.arrow.api.MapboxRouteArrowApi
import com.mapbox.navigation.ui.maps.route.arrow.api.MapboxRouteArrowView
import com.mapbox.navigation.ui.maps.route.arrow.model.RouteArrowOptions
import com.mapbox.navigation.ui.maps.route.line.api.MapboxRouteLineApi
import com.mapbox.navigation.ui.maps.route.line.api.MapboxRouteLineView
import com.mapbox.navigation.ui.maps.route.line.model.MapboxRouteLineApiOptions
import com.mapbox.navigation.ui.maps.route.line.model.MapboxRouteLineViewOptions
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.NearbyCustomer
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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.startLocationTracking()
        }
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
            OfficialMapboxNavigationExperience(
                state = state,
                modifier = Modifier.fillMaxSize(),
                onStopNavigation = viewModel::requestNavigationFinish,
                onNextStop = viewModel::navigateToNextStop,
                onShowPendingStops = viewModel::showPendingStops,
                onStopMarkerClick = viewModel::openAttendance
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            val attendanceCustomer = state.attendanceCustomerId?.let { customerId ->
                state.optimizedStops.firstOrNull { it.customer.id == customerId }?.customer
                    ?: state.nearbyCustomers.firstOrNull { it.customer.id == customerId }?.customer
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
                    onCheckout = viewModel::checkoutActiveAttendance,
                    onNewCheckIn = { viewModel.startCustomerCheckIn(attendanceCustomer) },
                    onCall = { ExternalIntents.dial(context, attendanceCustomer.phone) },
                    onSaveOutcome = { wasVisited, feedback, notVisitedReason, commercialOutcome, nextAction, nextActionDueDate ->
                        viewModel.saveAttendanceOutcome(
                            customer = attendanceCustomer,
                            wasVisited = wasVisited,
                            feedback = feedback,
                            notVisitedReason = notVisitedReason,
                            commercialOutcome = commercialOutcome,
                            nextAction = nextAction,
                            nextActionDueDate = nextActionDueDate
                        )
                    }
                )
            }
            if (state.showIncompleteRouteDialog) {
                IncompleteRouteSheet(
                    completedStops = state.completedStopCount(),
                    totalStops = state.optimizedStops.size,
                    isSaving = state.isFinishingNavigation,
                    onDismiss = viewModel::dismissIncompleteRouteDialog,
                    onConfirm = viewModel::finishNavigationAsNotCompleted
                )
            }
            if (state.showPendingStopsSheet) {
                PendingStopsSheet(
                    state = state,
                    onDismiss = viewModel::dismissPendingStops,
                    onNavigateToStop = viewModel::navigateToPendingStop
                )
            }
        }
        return
    }

    // Uma rota recebida da agenda nunca deve cair no criador de rota. Enquanto
    // o GPS e o Mapbox sao preparados, mantemos um estado de passagem claro.
    if (sharedRouteId != null) {
        SharedRouteLaunchingScreen(
            routeName = state.sharedRouteName,
            hasLoadedRoute = state.activeSharedRouteId == sharedRouteId,
            hasLocation = state.currentLocation != null,
            isLoading = state.isRouteLoading,
            message = state.message,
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
                    onAddressChange = viewModel::setAddressQuery,
                    onSearchAddress = viewModel::searchAddress,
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
                    onSave = viewModel::saveRoute,
                    onStartNavigation = viewModel::startNavigation,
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
private fun PendingStopsSheet(
    state: VisitUiState,
    onDismiss: () -> Unit,
    onNavigateToStop: (Long) -> Unit
) {
    val pendingStops = state.pendingStops()

    MinumBottomSheet(
        eyebrow = "Navegação",
        title = "Pendências da rota",
        subtitle = "Escolha a parada para a qual deseja navegar. Nenhum atendimento será apagado.",
        onDismiss = onDismiss,
        headerTrailing = {
            MinumPill(text = MinumFormat.integer(pendingStops.size), tone = MinumTone.Mint, small = true)
        }
    ) {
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
    }
}

@Composable
internal fun RouteBottomSheetContent(
    state: VisitUiState,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onApplyCoordinate: () -> Unit,
    onAddressChange: (String) -> Unit,
    onSearchAddress: () -> Unit,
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
    onSave: () -> Unit,
    onStartNavigation: () -> Unit,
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
                onSave = onSave,
                onStartNavigation = onStartNavigation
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
                onAddressChange = onAddressChange,
                onSearchAddress = onSearchAddress,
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
                        small = true
                    )
                }
            )
        }
        if (state.nearbyCustomers.isEmpty()) {
            item {
                EmptyState(
                    title = if (state.origin == null) "Defina o ponto de partida" else "Nenhum cliente no raio",
                    message = if (state.origin == null) {
                        "Use endereço, coordenadas, toque no mapa, sua posição ou um cliente da base."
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
    onAddressChange: (String) -> Unit,
    onSearchAddress: () -> Unit,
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
            color = MinumColors.Panel,
            border = BorderStroke(MinumSizes.Border, MinumColors.CardBorder)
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

        PlannerFieldLabel("Buscar um endereço")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.addressQuery,
                onValueChange = onAddressChange,
                label = { Text("Endereço ou cidade") },
                singleLine = true,
                shape = RoundedCornerShape(MinumRadii.Control),
                colors = MinumTextFieldDefaults.colors(),
                modifier = Modifier.weight(1f)
            )
            if (state.isGeocoding) {
                Box(modifier = Modifier.size(MinumSizes.TouchTarget), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(MinumSizes.IconControl),
                        color = MinumColors.Primary,
                        strokeWidth = MinumSizes.Border * 2
                    )
                }
            } else {
                MinumOutlineIconButton(
                    icon = Icons.Default.Search,
                    contentDescription = "Buscar endereço",
                    onClick = onSearchAddress
                )
            }
        }

        PlannerFieldLabel("Ou use coordenadas")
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
        ) {
            MinumButton(
                text = if (state.isLocating) "Localizando" else "Minha posição",
                onClick = onUseCurrentLocation,
                enabled = !state.isLocating,
                variant = MinumButtonVariant.Secondary,
                icon = Icons.Default.MyLocation,
                modifier = Modifier.weight(1f)
            )
            MinumButton(
                text = "Cliente base",
                onClick = onPickCustomer,
                variant = MinumButtonVariant.Secondary,
                icon = Icons.Default.Business,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = "Você também pode tocar no mapa para marcar o ponto de partida.",
            style = MinumTextStyles.Help,
            color = MinumColors.TextSecondary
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

@Composable
private fun VisitMap(
    state: VisitUiState,
    modifier: Modifier,
    onMapClick: (Coordinate) -> Unit,
    onMarkerClick: (Long) -> Unit
) {
    val mapViewportState = rememberMapViewportState {
        setCameraOptions {
            center(Point.fromLngLat(-46.6333, -23.5505))
            zoom(11.0)
        }
    }

    LaunchedEffect(state.origin) {
        val origin = state.origin
        if (origin != null) {
            mapViewportState.easeTo(
                CameraOptions.Builder()
                    .center(Point.fromLngLat(origin.longitude, origin.latitude))
                    .zoom(13.5)
                    .build()
            )
        }
    }

    val originPoint = state.origin?.let { Point.fromLngLat(it.longitude, it.latitude) }
    val currentLocationPoint = state.currentLocation?.let { Point.fromLngLat(it.longitude, it.latitude) }
    val roadLinePoints = state.roadRoutePoints.map {
        Point.fromLngLat(it.longitude, it.latitude)
    }

    Box(modifier = modifier) {
        MapboxMap(
            modifier = Modifier.fillMaxSize(),
            mapViewportState = mapViewportState,
            onMapClickListener = { point ->
                onMapClick(Coordinate(point.latitude(), point.longitude()))
                true
            },
            style = {
                if (state.mapMode == "SATELLITE") {
                    MapboxStandardSatelliteStyle()
                } else {
                    MapboxStandardStyle()
                }
            }
        ) {
            if (originPoint != null) {
                // Marcador do prospecto/origem escolhido pelo vendedor.
                CircleAnnotation(point = originPoint) {
                    circleColor = MinumColors.MapStart
                    circleRadius = 8.0
                    circleStrokeColor = MinumColors.MapPinStroke
                    circleStrokeWidth = 2.5
                }
            }

            if (currentLocationPoint != null) {
                // Posicao ao vivo do vendedor, atualizada pelo GPS do aparelho.
                CircleAnnotation(point = currentLocationPoint) {
                    circleColor = MinumColors.MapCurrentLocation
                    circleRadius = 9.0
                    circleStrokeColor = MinumColors.MapPinStroke
                    circleStrokeWidth = 3.0
                }
            }

            state.nearbyCustomers.forEach { item ->
                val selected = item.customer.id in state.selectedCustomerIds
                val navCoord = item.customer.navigationCoordinate
                val customerPoint = Point.fromLngLat(navCoord.longitude, navCoord.latitude)

                // Clientes: azul quando selecionados, verde da marca quando apenas listados.
                CircleAnnotation(point = customerPoint) {
                    interactionsState.onClicked {
                        onMarkerClick(item.customer.id)
                        true
                    }
                    circleColor = if (selected) MinumColors.MapCustomerSelected else MinumColors.MapCustomer
                    circleRadius = if (selected) 7.0 else 6.0
                    circleStrokeColor = MinumColors.MapPinStroke
                    circleStrokeWidth = 2.0
                }
            }

            if (roadLinePoints.size > 1) {
                // Linha real calculada pelo Mapbox Directions, seguindo ruas e restricoes de direcao.
                PolylineAnnotation(points = roadLinePoints) {
                    lineColor = MinumColors.MapRouteLine
                    lineWidth = 5.0
                }
            }
        }
    }
}


/** Solicita um motivo antes de encerrar uma rota que ainda possui pendencias. */
@Composable
private fun IncompleteRouteSheet(
    completedStops: Int,
    totalStops: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val isReasonValid = reason.trim().isNotBlank()

    MinumBottomSheet(
        eyebrow = "Encerrar navegação",
        title = "Encerrar rota não realizada",
        onDismiss = onDismiss,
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
            isError = reason.isNotBlank() && !isReasonValid,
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

@OptIn(ExperimentalPreviewMapboxNavigationAPI::class)
@SuppressLint("MissingPermission")
@Composable
private fun OfficialMapboxNavigationExperience(
    state: VisitUiState,
    modifier: Modifier,
    onStopNavigation: () -> Unit,
    onNextStop: () -> Unit,
    onShowPendingStops: () -> Unit,
    onStopMarkerClick: (Customer) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapboxNavigationInstance by remember { mutableStateOf<MapboxNavigation?>(null) }
    var navigationController by remember { mutableStateOf<OfficialNavigationController?>(null) }
    var requestedRouteKey by remember { mutableStateOf<String?>(null) }
    val navigationPresentationState = remember { mutableStateOf(NavigationPresentationState()) }
    val uiHandler = remember { Handler(Looper.getMainLooper()) }
    val navigationPresentation = navigationPresentationState.value
    val navigationTarget = state.optimizedStops
        .firstOrNull { it.customer.id == state.navigationTargetCustomerId }
    val pendingStopCount = state.pendingStops().size

    val navigationObserver = remember {
        object : MapboxNavigationObserver {
            override fun onAttached(mapboxNavigation: MapboxNavigation) {
                mapboxNavigationInstance = mapboxNavigation
                navigationController?.attach(mapboxNavigation)
            }

            override fun onDetached(mapboxNavigation: MapboxNavigation) {
                navigationController?.detach(mapboxNavigation)
                if (mapboxNavigationInstance == mapboxNavigation) {
                    mapboxNavigationInstance = null
                }
            }
        }
    }

    LaunchedEffect(mapboxNavigationInstance, navigationController) {
        val navigation = mapboxNavigationInstance
        val controller = navigationController
        if (navigation != null && controller != null) {
            controller.attach(navigation)
        }
    }

    DisposableEffect(lifecycleOwner, navigationObserver) {
        MapboxNavigationApp.attach(lifecycleOwner)
        MapboxNavigationApp.registerObserver(navigationObserver)
        onDispose {
            navigationController?.detach(mapboxNavigationInstance)
            mapboxNavigationInstance?.setNavigationRoutes(emptyList())
            mapboxNavigationInstance?.stopTripSession()
            MapboxNavigationApp.unregisterObserver(navigationObserver)
            MapboxNavigationApp.detach(lifecycleOwner)
        }
    }

    LaunchedEffect(mapboxNavigationInstance, state.navigationWaypoints) {
        val navigation = mapboxNavigationInstance ?: return@LaunchedEffect
        val waypoints = state.navigationWaypoints
        if (waypoints.size < 2) {
            requestedRouteKey = null
            navigation.setNavigationRoutes(emptyList())
            navigationController?.clearRoute()
            return@LaunchedEffect
        }

        val routeKey = waypoints.joinToString("|") { "${it.latitude},${it.longitude}" }
        if (requestedRouteKey == routeKey) return@LaunchedEffect
        requestedRouteKey = routeKey
        navigationPresentationState.value = NavigationPresentationState(
            instruction = "Atualizando percurso",
            maneuverDistanceLabel = "Calculando a melhor rota pelas ruas"
        )

        val points = waypoints.map { Point.fromLngLat(it.longitude, it.latitude) }
        navigation.requestRoutes(
            RouteOptions.builder()
                .applyDefaultNavigationOptions()
                .applyLanguageAndVoiceUnitOptions(context)
                .coordinatesList(points)
                .waypointNamesList(
                    listOf(
                        "Sua posição",
                        navigationTarget?.customer?.name ?: "Próxima parada"
                    )
                )
                .build(),
            object : NavigationRouterCallback {
                override fun onRoutesReady(
                    routes: List<NavigationRoute>,
                    routerOrigin: String
                ) {
                    navigation.setNavigationRoutes(routes)
                    navigation.startTripSession(withForegroundService = false)
                    navigationController?.followRoute()
                }

                override fun onFailure(reasons: List<RouterFailure>, routeOptions: RouteOptions) {
                    requestedRouteKey = null
                    uiHandler.post {
                        navigationPresentationState.value = NavigationPresentationState(
                            instruction = "Não foi possível atualizar o trajeto",
                            maneuverDistanceLabel = "Confira a conexão e tente novamente"
                        )
                    }
                }

                override fun onCanceled(routeOptions: RouteOptions, routerOrigin: String) {
                    requestedRouteKey = null
                }
            }
        )
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                val mapView = MapView(viewContext)
                val locationProvider = NavigationLocationProvider()

                mapView.location.apply {
                    setLocationProvider(locationProvider)
                    locationPuck = LocationPuck2D(
                        bearingImage = ImageHolder.from(com.mapbox.navigation.ui.maps.R.drawable.mapbox_navigation_puck_icon)
                    )
                    enabled = true
                    puckBearingEnabled = true
                }
                state.navigationWaypoints.firstOrNull()?.let { start ->
                    mapView.getMapboxMap().setCamera(
                        CameraOptions.Builder()
                            .center(Point.fromLngLat(start.longitude, start.latitude))
                            .zoom(15.5)
                            .pitch(45.0)
                            .build()
                    )
                }

                navigationController = OfficialNavigationController(
                    context = viewContext,
                    mapView = mapView,
                    locationProvider = locationProvider,
                    onNavigationPresentationChange = { presentation ->
                        navigationPresentationState.value = presentation
                    }
                )
                val controller = navigationController
                mapView.getMapboxMap().loadStyle(Style.STANDARD) {
                    controller?.renderStopMarkers(
                        stops = state.optimizedStops,
                        stopVisitStatuses = state.stopVisitStatuses,
                        navigationTargetCustomerId = state.navigationTargetCustomerId,
                        deferredCustomerIds = state.deferredNavigationCustomerIds,
                        onStopMarkerClick = onStopMarkerClick
                    )
                }

                mapView
            },
            update = {
                navigationController?.renderStopMarkers(
                    stops = state.optimizedStops,
                    stopVisitStatuses = state.stopVisitStatuses,
                    navigationTargetCustomerId = state.navigationTargetCustomerId,
                    deferredCustomerIds = state.deferredNavigationCustomerIds,
                    onStopMarkerClick = onStopMarkerClick
                )
            }
        )

        NavigationGuidanceOverlay(
            presentation = navigationPresentation,
            destinationName = navigationTarget?.customer?.name,
            pendingStopCount = pendingStopCount,
            onNextStop = onNextStop,
            onShowPendingStops = onShowPendingStops,
            onStopNavigation = onStopNavigation,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private class OfficialNavigationController(
    context: Context,
    private val mapView: MapView,
    private val locationProvider: NavigationLocationProvider,
    private val onNavigationPresentationChange: (NavigationPresentationState) -> Unit
) {
    private val mapboxMap = mapView.getMapboxMap()
    private val viewportDataSource = MapboxNavigationViewportDataSource(mapboxMap)
    private val navigationCamera = NavigationCamera(
        mapboxMap = mapboxMap,
        cameraPlugin = mapView.camera,
        viewportDataSource = viewportDataSource
    )
    private val routeLineApi = MapboxRouteLineApi(MapboxRouteLineApiOptions.Builder().build())
    private val routeLineView = MapboxRouteLineView(MapboxRouteLineViewOptions.Builder(context).build())
    private val routeArrowApi = MapboxRouteArrowApi()
    private val routeArrowView = MapboxRouteArrowView(RouteArrowOptions.Builder(context).build())
    private val mainHandler = Handler(Looper.getMainLooper())
    private var attachedNavigation: MapboxNavigation? = null
    private var stopAnnotationManager: CircleAnnotationManager? = null
    private val customerByAnnotationId = mutableMapOf<String, Customer>()
    private var onStopMarkerClick: (Customer) -> Unit = {}

    private val locationObserver = object : LocationObserver {
        override fun onNewRawLocation(rawLocation: com.mapbox.common.location.Location) = Unit

        override fun onNewLocationMatcherResult(locationMatcherResult: LocationMatcherResult) {
            val enhancedLocation = locationMatcherResult.enhancedLocation
            locationProvider.changePosition(enhancedLocation, locationMatcherResult.keyPoints)
            viewportDataSource.onLocationChanged(enhancedLocation)
            viewportDataSource.evaluate()
            navigationCamera.requestNavigationCameraToFollowing()
        }
    }

    private val routesObserver = RoutesObserver { result ->
        val routes = result.navigationRoutes
        if (routes.isEmpty()) {
            clearRoute()
        } else {
            routeLineApi.setNavigationRoutes(routes) { routeDrawData ->
                mapboxMap.getStyle { style ->
                    routeLineView.renderRouteDrawData(style, routeDrawData)
                }
            }

            routes.firstOrNull()?.let { route ->
                publishNavigationPresentation(
                    NavigationPresentationState(
                        instruction = "Siga pela rota planejada",
                        maneuverDistanceLabel = "Aguardando sua posição",
                        remainingDistanceMeters = route.directionsRoute.distance(),
                        remainingDurationSeconds = route.directionsRoute.duration(),
                        isRouteReady = true
                    )
                )
                viewportDataSource.onRouteChanged(route)
                viewportDataSource.evaluate()
                followRoute()
            }
        }
    }

    private val routeProgressObserver = RouteProgressObserver { routeProgress ->
        viewportDataSource.onRouteProgressChanged(routeProgress)
        viewportDataSource.evaluate()
        navigationCamera.requestNavigationCameraToFollowing()

        routeLineApi.updateWithRouteProgress(routeProgress) { update ->
            mapboxMap.getStyle { style ->
                routeLineView.renderRouteLineUpdate(style, update)
            }
        }

        mapboxMap.getStyle { style ->
            routeArrowView.renderManeuverUpdate(
                style,
                routeArrowApi.addUpcomingManeuverArrow(routeProgress)
            )
        }

        val stepProgress = routeProgress.currentLegProgress?.currentStepProgress
        val instruction = stepProgress?.step?.maneuver()?.instruction()
            ?.takeIf { it.isNotBlank() }
            ?: "Siga pela rota"
        val nextManeuverDistance = stepProgress?.distanceRemaining?.toDouble()
            ?: routeProgress.distanceRemaining.toDouble()
        val remainingDistanceMeters = routeProgress.distanceRemaining.toDouble()
        val remainingDurationSeconds = routeProgress.durationRemaining
        publishNavigationPresentation(
            NavigationPresentationState(
                instruction = instruction,
                maneuverDistanceLabel = "Em ${formatDistance(nextManeuverDistance)}",
                remainingDistanceMeters = remainingDistanceMeters,
                remainingDurationSeconds = remainingDurationSeconds,
                isRouteReady = true
            )
        )
    }

    fun attach(mapboxNavigation: MapboxNavigation) {
        if (attachedNavigation == mapboxNavigation) return
        detach(attachedNavigation)
        attachedNavigation = mapboxNavigation
        mapboxNavigation.registerLocationObserver(locationObserver)
        mapboxNavigation.registerRoutesObserver(routesObserver)
        mapboxNavigation.registerRouteProgressObserver(routeProgressObserver)
    }

    fun detach(mapboxNavigation: MapboxNavigation?) {
        val navigation = mapboxNavigation ?: return
        if (attachedNavigation != navigation) return
        navigation.unregisterLocationObserver(locationObserver)
        navigation.unregisterRoutesObserver(routesObserver)
        navigation.unregisterRouteProgressObserver(routeProgressObserver)
        mapboxMap.getStyle { style ->
            routeArrowView.render(style, routeArrowApi.clearArrows())
            routeLineApi.clearRouteLine { clearValue ->
                routeLineView.renderClearRouteLineValue(style, clearValue)
            }
        }
        routeLineApi.cancel()
        attachedNavigation = null
    }

    fun followRoute() {
        viewportDataSource.evaluate()
        navigationCamera.requestNavigationCameraToOverview()
        navigationCamera.requestNavigationCameraToFollowing()
    }

    fun clearRoute() {
        mapboxMap.getStyle { style ->
            routeArrowView.render(style, routeArrowApi.clearArrows())
            routeLineApi.clearRouteLine { clearValue ->
                routeLineView.renderClearRouteLineValue(style, clearValue)
            }
        }
        publishNavigationPresentation(
            NavigationPresentationState(
                instruction = "Nenhuma parada ativa",
                maneuverDistanceLabel = "Escolha uma pendência para continuar"
            )
        )
    }

    private fun publishNavigationPresentation(presentation: NavigationPresentationState) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            onNavigationPresentationChange(presentation)
        } else {
            mainHandler.post { onNavigationPresentationChange(presentation) }
        }
    }

    /** Desenha as paradas da rota e conecta cada marcador a gaveta de feedback. */
    fun renderStopMarkers(
        stops: List<NearbyCustomer>,
        stopVisitStatuses: Map<Long, String>,
        navigationTargetCustomerId: Long?,
        deferredCustomerIds: Set<Long>,
        onStopMarkerClick: (Customer) -> Unit
    ) {
        this.onStopMarkerClick = onStopMarkerClick
        mapboxMap.getStyle {
            val manager = stopAnnotationManager ?: mapView.annotations
                .createCircleAnnotationManager()
                .also { annotationManager ->
                    annotationManager.addClickListener { annotation ->
                        customerByAnnotationId[annotation.id]?.let(this.onStopMarkerClick)
                        true
                    }
                    stopAnnotationManager = annotationManager
                }

            manager.deleteAll()
            customerByAnnotationId.clear()
            stops.forEach { stop ->
                val customer = stop.customer
                val markerColor = when {
                    customer.id == navigationTargetCustomerId -> MinumColors.MapTarget.toArgb()
                    stopVisitStatuses[customer.id] == "visited" -> MinumColors.MapVisited.toArgb()
                    stopVisitStatuses[customer.id] == "not_visited" -> MinumColors.MapNotVisited.toArgb()
                    customer.id in deferredCustomerIds -> MinumColors.MapDeferred.toArgb()
                    else -> MinumColors.MapPending.toArgb()
                }
                val markerStrokeColor = if (customer.id == navigationTargetCustomerId) {
                    MinumColors.MapTargetStroke.toArgb()
                } else {
                    MinumColors.MapPinStroke.toArgb()
                }
                val annotation = manager.create(
                    CircleAnnotationOptions()
                        .withPoint(
                            Point.fromLngLat(
                                customer.navigationCoordinate.longitude,
                                customer.navigationCoordinate.latitude
                            )
                        )
                        .withCircleColor(markerColor)
                        .withCircleRadius(10.0)
                        .withCircleStrokeColor(markerStrokeColor)
                        .withCircleStrokeWidth(3.0)
                )
                customerByAnnotationId[annotation.id] = customer
            }
        }
    }
}

/** Dados de percurso recebidos dos observadores oficiais do Mapbox Navigation. */
private data class NavigationPresentationState(
    val instruction: String = "Preparando navegação",
    val maneuverDistanceLabel: String = "Aguardando GPS",
    val remainingDistanceMeters: Double? = null,
    val remainingDurationSeconds: Double? = null,
    val isRouteReady: Boolean = false
)

/**
 * Sobreposicao Compose que deixa a navegacao legivel com uma mao, sem cobrir
 * o mapa com controles nativos. A rota, a seta e os recalculos continuam sob
 * responsabilidade integral do SDK oficial do Mapbox.
 */
@Composable
private fun NavigationGuidanceOverlay(
    presentation: NavigationPresentationState,
    destinationName: String?,
    pendingStopCount: Int,
    onNextStop: () -> Unit,
    onShowPendingStops: () -> Unit,
    onStopNavigation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActiveDestination = !destinationName.isNullOrBlank()
    val hasAnotherStop = hasActiveDestination && pendingStopCount > 1
    val distanceLabel = presentation.remainingDistanceMeters?.let(::formatDistance)
        ?: if (presentation.isRouteReady) "Calculando" else MinumMissingValue
    val durationLabel = presentation.remainingDurationSeconds?.let(::formatDuration)
        ?: if (presentation.isRouteReady) "Calculando" else MinumMissingValue
    val etaLabel = presentation.remainingDurationSeconds?.let(::formatEta) ?: MinumMissingValue

    Box(modifier = modifier) {
        // Painel da manobra: fundo escuro da marca para leitura rapida sobre o mapa.
        Surface(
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
                    MinumEyebrow("Próxima manobra", color = MinumColors.OnDark)
                    Text(
                        text = presentation.instruction,
                        style = MinumTextStyles.SheetTitle,
                        color = MinumColors.OnPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = presentation.maneuverDistanceLabel,
                        style = MinumTextStyles.Help,
                        color = MinumColors.OnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Md)
                .fillMaxWidth(),
            shape = RoundedCornerShape(MinumRadii.Card),
            color = MinumColors.Surface,
            contentColor = MinumColors.Text,
            shadowElevation = MinumSizes.SheetShadow,
            border = BorderStroke(MinumSizes.Border, MinumColors.CardBorder)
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
                        MinumEyebrow("Próxima parada")
                        Text(
                            text = destinationName ?: "Escolha uma pendência para continuar",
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
                ) {
                    MinumButton(
                        text = "Pendências",
                        onClick = onShowPendingStops,
                        enabled = pendingStopCount > 0,
                        variant = MinumButtonVariant.Outline,
                        icon = Icons.Default.Route,
                        modifier = Modifier.weight(1f)
                    )
                    MinumButton(
                        text = if (hasAnotherStop) "Próxima" else "Escolher",
                        onClick = if (hasAnotherStop) onNextStop else onShowPendingStops,
                        enabled = if (hasAnotherStop) true else pendingStopCount > 0,
                        icon = Icons.Default.Navigation,
                        modifier = Modifier.weight(1f)
                    )
                }

                MinumTextButton(
                    text = "Encerrar navegação",
                    onClick = onStopNavigation,
                    danger = true,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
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
    onSave: () -> Unit,
    onStartNavigation: () -> Unit
) {
    val routeDistance = state.roadRouteDistanceMeters
    val routeDuration = state.roadRouteDurationSeconds
    val selectedCount = state.selectedCustomerIds.size
    val quotaReached = !state.isRouteQuotaLoading &&
        state.dailyRoutesCreated >= state.dailyRouteLimit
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

        MinumKpiRow {
            MinumKpiCard(
                label = "Distância",
                value = routeDistance?.let(::formatDistance) ?: MinumMissingValue,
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

        if (quotaReached) {
            MinumCallout(
                tone = MinumCalloutTone.Danger,
                text = "Limite diário de ${MinumFormat.integer(state.dailyRouteLimit)} rotas atingido."
            )
        } else {
            Text(
                text = if (state.isRouteQuotaLoading) {
                    "Verificando seu limite diário de rotas..."
                } else {
                    "${MinumFormat.integer(state.dailyRoutesCreated)} de ${MinumFormat.integer(state.dailyRouteLimit)} rotas criadas hoje"
                },
                style = MinumTextStyles.Help,
                color = MinumColors.TextSecondary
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

        MinumButton(
            text = when {
                state.isSaving -> "Salvando rota"
                state.isRouteQuotaLoading -> "Verificando limite"
                quotaReached -> "Limite diário atingido"
                else -> "Salvar rota"
            },
            onClick = onSave,
            enabled = selectedCount > 0 &&
                !state.isSaving &&
                !state.isRouteQuotaLoading &&
                !quotaReached,
            loading = state.isSaving,
            modifier = Modifier.fillMaxWidth()
        )

        MinumButton(
            text = "Iniciar navegação",
            onClick = onStartNavigation,
            enabled = state.roadRoutePoints.size > 1 && !state.isRouteLoading,
            variant = MinumButtonVariant.Secondary,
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
        title = { Text("Selecionar cliente principal", style = MinumTextStyles.SheetTitle) },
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
