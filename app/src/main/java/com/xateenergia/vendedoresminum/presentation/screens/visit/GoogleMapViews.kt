package com.xateenergia.vendedoresminum.presentation.screens.visit

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.libraries.navigation.ListenableResultFuture
import com.google.android.libraries.navigation.NavigationApi
import com.google.android.libraries.navigation.NavigationView
import com.google.android.libraries.navigation.Navigator
import com.google.android.libraries.navigation.RoutingOptions
import com.google.android.libraries.navigation.SimulationOptions
import com.google.android.libraries.navigation.Waypoint
import com.xateenergia.vendedoresminum.R
import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.utils.ExternalIntents
import com.xateenergia.vendedoresminum.shared.navigation.DestinationGuard
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.ceil

private val DEFAULT_CENTER = LatLng(-23.5505, -46.6333)
private const val DEFAULT_ZOOM = 11f
private const val ORIGIN_ZOOM = 13.5f
private const val ROUTE_LINE_WIDTH_DP = 5f
private const val SIMULATION_SPEED = 5f
private const val TIME_THRESHOLD_SECONDS = 10
private const val DISTANCE_THRESHOLD_METERS = 50

/**
 * Mapa do Criar rota, pelo Maps SDK que vem dentro do Navigation SDK do Google.
 * Mostra a origem, a posicao do vendedor, os clientes no raio e a linha da rota.
 */
@Composable
internal fun VisitMap(
    state: VisitUiState,
    modifier: Modifier,
    onMapClick: (Coordinate) -> Unit,
    onMarkerClick: (Long) -> Unit
) {
    val context = LocalContext.current
    val hasGoogleKey = remember(context) { context.getString(R.string.google_maps_api_key).isNotBlank() }
    if (!hasGoogleKey) {
        // Sem chave o Maps SDK nao desenha o mapa (e pode falhar ao abrir):
        // o resto da tela continua funcionando.
        MapUnavailable(modifier)
        return
    }
    GoogleVisitMap(state, modifier, onMapClick, onMarkerClick)
}

@Composable
private fun MapUnavailable(modifier: Modifier) {
    Box(
        modifier = modifier.background(MinumColors.Track),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Mapa indisponível: chave do Google não configurada",
            style = MinumTextStyles.Help,
            color = MinumColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(MinumSpacing.Xl)
        )
    }
}

@Composable
private fun GoogleVisitMap(
    state: VisitUiState,
    modifier: Modifier,
    onMapClick: (Coordinate) -> Unit,
    onMarkerClick: (Long) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val mapView = remember {
        MapView(
            context,
            GoogleMapOptions().camera(CameraPosition.fromLatLngZoom(DEFAULT_CENTER, DEFAULT_ZOOM))
        ).apply { onCreate(null) }
    }
    ForwardLifecycle(
        onStart = mapView::onStart,
        onResume = mapView::onResume,
        onPause = mapView::onPause,
        onStop = mapView::onStop,
        onDestroy = mapView::onDestroy
    )

    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.uiSettings.isMapToolbarEnabled = false
            map.setOnMapClickListener { point ->
                currentOnMapClick(Coordinate(point.latitude, point.longitude))
            }
            map.setOnMarkerClickListener { marker ->
                (marker.tag as? Long)?.let(currentOnMarkerClick)
                true
            }
            googleMap = map
        }
    }

    LaunchedEffect(googleMap, state.mapMode) {
        googleMap?.mapType = if (state.mapMode == "SATELLITE") {
            GoogleMap.MAP_TYPE_HYBRID
        } else {
            GoogleMap.MAP_TYPE_NORMAL
        }
    }

    LaunchedEffect(googleMap, state.origin) {
        val map = googleMap ?: return@LaunchedEffect
        val origin = state.origin ?: return@LaunchedEffect
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(origin.toLatLng(), ORIGIN_ZOOM))
    }

    LaunchedEffect(
        googleMap,
        state.origin,
        state.currentLocation,
        state.nearbyCustomers,
        state.selectedCustomerIds,
        state.roadRoutePoints
    ) {
        val map = googleMap ?: return@LaunchedEffect
        map.clear()

        if (state.roadRoutePoints.size > 1) {
            // Linha calculada pela Routes API, seguindo as ruas.
            map.addPolyline(
                PolylineOptions()
                    .addAll(state.roadRoutePoints.map { it.toLatLng() })
                    .color(MinumColors.MapRouteLine.toArgb())
                    .width(ROUTE_LINE_WIDTH_DP * density)
            )
        }

        state.nearbyCustomers.forEach { item ->
            val selected = item.customer.id in state.selectedCustomerIds
            // Clientes: azul quando selecionados, verde da marca quando apenas listados.
            map.addMarker(
                circleMarker(
                    context = context,
                    position = item.customer.navigationCoordinate.toLatLng(),
                    fill = if (selected) MinumColors.MapCustomerSelected else MinumColors.MapCustomer,
                    radiusDp = if (selected) 7f else 6f,
                    strokeDp = 2f
                )
            )?.tag = item.customer.id
        }

        state.origin?.let { origin ->
            // Marcador do prospecto/origem escolhido pelo vendedor.
            map.addMarker(
                circleMarker(context, origin.toLatLng(), MinumColors.MapStart, radiusDp = 8f, strokeDp = 2.5f)
            )
        }

        state.currentLocation?.let { location ->
            // Posicao ao vivo do vendedor, atualizada pelo GPS do aparelho.
            map.addMarker(
                circleMarker(context, location.toLatLng(), MinumColors.MapCurrentLocation, radiusDp = 9f, strokeDp = 3f)
            )
        }
    }

    Box(modifier = modifier) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { mapView })
    }
}

/** Mensagens e numeros do trajeto mostrados na sobreposicao da navegacao. */
internal data class NavigationPresentationState(
    /** Aviso no topo enquanto nao ha guia; com a rota ativa, o cabecalho do Google mostra as manobras. */
    val statusMessage: String? = "Preparando navegação",
    val statusDetail: String? = "Aguardando o GPS e os termos do Google",
    val remainingDistanceMeters: Double? = null,
    val remainingDurationSeconds: Double? = null,
    val isRouteReady: Boolean = false,
    val canRetry: Boolean = false,
    /** Chegou a parada: aviso sem bloquear, com o check-in em destaque. */
    val hasArrived: Boolean = false
)

/**
 * Sessao de navegacao do app inteiro (sobrevive a tela girando): guarda o
 * destino ja enviado ao Navigation SDK para nunca cobrar o mesmo duas vezes.
 */
internal object NavigationSession {
    val guard = DestinationGuard()
}

/**
 * Navegacao guiada pelo Navigation SDK do Google. O SDK desenha a rota, fala as
 * manobras e recalcula o caminho; o app mantem um destino por vez (a parada
 * atual) e mostra por cima o cartao da parada, as metricas e as acoes.
 */
@SuppressLint("MissingPermission")
@Composable
internal fun GoogleNavigationExperience(
    state: VisitUiState,
    modifier: Modifier,
    onStopNavigation: () -> Unit,
    onNextStop: () -> Unit,
    onShowPendingStops: () -> Unit,
    onStopMarkerClick: (Customer) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val simulate = remember(context) {
        context.getString(R.string.navigation_simulate).trim().equals("true", ignoreCase = true)
    }
    val navigationView = remember { NavigationView(context).apply { onCreate(null) } }
    ForwardLifecycle(
        onStart = navigationView::onStart,
        onResume = navigationView::onResume,
        onPause = navigationView::onPause,
        onStop = navigationView::onStop,
        onDestroy = navigationView::onDestroy
    )

    var navigator by remember { mutableStateOf<Navigator?>(null) }
    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var presentation by remember { mutableStateOf(NavigationPresentationState()) }
    var attempt by remember { mutableIntStateOf(0) }
    var overlayBottomPx by remember { mutableIntStateOf(0) }
    val currentOnStopMarkerClick by rememberUpdatedState(onStopMarkerClick)
    val stopMarkers = remember { mutableListOf<Marker>() }

    val navigationTarget = state.optimizedStops
        .firstOrNull { it.customer.id == state.navigationTargetCustomerId }
    val targetCoordinate = navigationTarget?.customer?.navigationCoordinate
    val openCustomer = state.openAttendanceCustomer()
    // So a parada e o ponto definem o destino; a posicao do vendedor nao entra,
    // senao cada atualizacao do GPS mandaria (e cobraria) um destino novo.
    val targetKey = navigationTarget?.let { stop ->
        DestinationGuard.keyFor(stop.customer.id.toString(), stop.customer.navigationCoordinate)
    }

    LaunchedEffect(navigationView) {
        // O painel do app cobre a parte de baixo; o cartao de chegada e o
        // velocimetro do Google ficariam escondidos atras dele.
        navigationView.setEtaCardEnabled(false)
        navigationView.setSpeedometerEnabled(false)
        navigationView.setTripProgressBarEnabled(false)
        navigationView.getMapAsync { map ->
            map.setOnMarkerClickListener { marker ->
                (marker.tag as? Customer)?.let(currentOnStopMarkerClick)
                true
            }
            googleMap = map
        }
    }

    // Abre o navegador do Google. Na primeira vez o proprio SDK mostra os termos de uso.
    DisposableEffect(activity, attempt) {
        var disposed = false
        if (activity == null) {
            presentation = NavigationPresentationState(
                statusMessage = "Não foi possível abrir a navegação",
                statusDetail = "Feche e abra a rota novamente."
            )
        } else {
            presentation = NavigationPresentationState()
            NavigationApi.getNavigator(activity, object : NavigationApi.NavigatorListener {
                override fun onNavigatorReady(readyNavigator: Navigator) {
                    if (disposed) {
                        readyNavigator.cleanup()
                        return
                    }
                    readyNavigator.setTaskRemovedBehavior(Navigator.TaskRemovedBehavior.QUIT_SERVICE)
                    navigator = readyNavigator
                }

                override fun onError(errorCode: Int) {
                    if (disposed) return
                    presentation = navigatorErrorPresentation(errorCode)
                }
            })
        }
        onDispose {
            disposed = true
            // Tela girando: o Google continua guiando e o destino nao e reenviado.
            val keepGuiding = activity?.isChangingConfigurations == true
            if (!keepGuiding) {
                navigator?.let { activeNavigator ->
                    activeNavigator.stopGuidance()
                    activeNavigator.clearDestinations()
                    activeNavigator.simulator.unsetUserLocation()
                    activeNavigator.cleanup()
                }
                NavigationSession.guard.release()
            }
            navigator = null
        }
    }

    // Distancia e tempo restantes, e o aviso de chegada.
    DisposableEffect(navigator) {
        val activeNavigator = navigator ?: return@DisposableEffect onDispose { }
        val timeListener = Navigator.RemainingTimeOrDistanceChangedListener {
            val timeAndDistance = activeNavigator.currentTimeAndDistance ?: return@RemainingTimeOrDistanceChangedListener
            presentation = presentation.copy(
                remainingDistanceMeters = timeAndDistance.meters.toDouble(),
                remainingDurationSeconds = timeAndDistance.seconds.toDouble(),
                isRouteReady = true
            )
        }
        val arrivalListener = Navigator.ArrivalListener { event ->
            activeNavigator.simulator.unsetUserLocation()
            presentation = presentation.copy(
                statusMessage = "Você chegou" + (event.waypoint?.title?.let { " a $it" } ?: ""),
                statusDetail = "Faça o check-in quando estiver com o cliente.",
                remainingDistanceMeters = 0.0,
                remainingDurationSeconds = 0.0,
                hasArrived = true
            )
        }
        activeNavigator.addRemainingTimeOrDistanceChangedListener(
            TIME_THRESHOLD_SECONDS,
            DISTANCE_THRESHOLD_METERS,
            timeListener
        )
        activeNavigator.addArrivalListener(arrivalListener)
        onDispose {
            activeNavigator.removeRemainingTimeOrDistanceChangedListener(timeListener)
            activeNavigator.removeArrivalListener(arrivalListener)
        }
    }

    // Um destino por vez: a parada atual escolhida pelo ViewModel. Cada destino
    // enviado ao Google conta na cobranca do Navigation SDK.
    LaunchedEffect(navigator, targetKey) {
        val activeNavigator = navigator ?: return@LaunchedEffect
        val target = targetCoordinate
        if (targetKey == null || target == null) {
            activeNavigator.stopGuidance()
            activeNavigator.clearDestinations()
            activeNavigator.simulator.unsetUserLocation()
            NavigationSession.guard.release()
            presentation = if (state.pendingStops().isEmpty()) {
                NavigationPresentationState(statusMessage = null, statusDetail = null)
            } else {
                NavigationPresentationState(
                    statusMessage = "Nenhuma parada ativa",
                    statusDetail = "Escolha uma pendência para continuar"
                )
            }
            return@LaunchedEffect
        }

        if (!NavigationSession.guard.claim(targetKey)) {
            // Mesmo destino (tela girou, app voltou do fundo, toque repetido):
            // o Google ja esta guiando ate ele; nada e enviado nem cobrado de novo.
            val timeAndDistance = activeNavigator.currentTimeAndDistance
            presentation = NavigationPresentationState(
                statusMessage = null,
                statusDetail = null,
                remainingDistanceMeters = timeAndDistance?.meters?.toDouble(),
                remainingDurationSeconds = timeAndDistance?.seconds?.toDouble(),
                isRouteReady = true
            )
            return@LaunchedEffect
        }

        presentation = NavigationPresentationState(
            statusMessage = "Calculando o trajeto",
            statusDetail = "Buscando o melhor caminho pelas ruas"
        )
        val waypoint = Waypoint.builder()
            .setLatLng(target.latitude, target.longitude)
            .setTitle(navigationTarget?.customer?.name ?: "Próxima parada")
            .build()
        val status = activeNavigator
            .setDestinations(listOf(waypoint), RoutingOptions().travelMode(RoutingOptions.TravelMode.DRIVING))
            .await()

        if (status == Navigator.RouteStatus.OK) {
            activeNavigator.startGuidance()
            if (simulate) {
                activeNavigator.simulator.simulateLocationsAlongExistingRoute(
                    SimulationOptions().speedMultiplier(SIMULATION_SPEED)
                )
            }
            googleMap?.followMyLocation(GoogleMap.CameraPerspective.TILTED)
            val timeAndDistance = activeNavigator.currentTimeAndDistance
            presentation = NavigationPresentationState(
                statusMessage = null,
                statusDetail = null,
                remainingDistanceMeters = timeAndDistance?.meters?.toDouble(),
                remainingDurationSeconds = timeAndDistance?.seconds?.toDouble(),
                isRouteReady = true
            )
        } else {
            NavigationSession.guard.release()
            presentation = routeErrorPresentation(status)
        }
    }

    // Paradas da rota no mapa da navegacao, coloridas pela situacao da visita.
    LaunchedEffect(
        googleMap,
        state.optimizedStops,
        state.stopVisitStatuses,
        state.navigationTargetCustomerId,
        state.deferredNavigationCustomerIds
    ) {
        val map = googleMap ?: return@LaunchedEffect
        // Remove so os marcadores do app: map.clear() apagaria tambem a rota do Google.
        stopMarkers.forEach { it.remove() }
        stopMarkers.clear()
        state.optimizedStops.forEach { stop ->
            val customer = stop.customer
            val isTarget = customer.id == state.navigationTargetCustomerId
            val fill = when {
                isTarget -> MinumColors.MapTarget
                state.stopVisitStatuses[customer.id] == "visited" -> MinumColors.MapVisited
                state.stopVisitStatuses[customer.id] == "not_visited" -> MinumColors.MapNotVisited
                customer.id in state.deferredNavigationCustomerIds -> MinumColors.MapDeferred
                else -> MinumColors.MapPending
            }
            map.addMarker(
                circleMarker(
                    context = context,
                    position = customer.navigationCoordinate.toLatLng(),
                    fill = fill,
                    radiusDp = 10f,
                    strokeDp = 3f,
                    stroke = if (isTarget) MinumColors.MapTargetStroke else MinumColors.MapPinStroke
                ).zIndex(if (isTarget) 1f else 0f)
            )?.let { marker ->
                marker.tag = customer
                stopMarkers += marker
            }
        }
    }

    // Os botoes do Google (como o de recentralizar) sobem acima do painel do app.
    LaunchedEffect(googleMap, overlayBottomPx) {
        googleMap?.setPadding(0, 0, 0, overlayBottomPx)
    }

    Box(modifier = modifier) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { navigationView })

        NavigationGuidanceOverlay(
            presentation = presentation,
            destinationName = navigationTarget?.customer?.name,
            pendingStopCount = state.pendingStops().size,
            onNextStop = onNextStop,
            onShowPendingStops = onShowPendingStops,
            onStopNavigation = onStopNavigation,
            onRetry = { attempt++ },
            onBottomPanelHeightChange = { overlayBottomPx = it },
            modifier = Modifier.fillMaxSize(),
            onCheckIn = (openCustomer ?: navigationTarget?.customer?.takeIf { presentation.hasArrived })
                ?.let { customer -> { currentOnStopMarkerClick(customer) } },
            checkInLabel = if (openCustomer != null) CONTINUE_ATTENDANCE_LABEL else CHECK_IN_LABEL,
            skipsCurrentStop = !state.currentTargetHasOutcome(),
            // Plano B discreto, tambem quando a navegacao do app falha.
            onOpenInMaps = targetCoordinate?.let { point -> { ExternalIntents.navigate(context, point); Unit } }
        )
    }
}

private fun navigatorErrorPresentation(errorCode: Int): NavigationPresentationState {
    val (message, detail) = when (errorCode) {
        NavigationApi.ErrorCode.TERMS_NOT_ACCEPTED ->
            "Termos do Google não aceitos" to "Aceite os termos de uso para navegar pelo app."
        NavigationApi.ErrorCode.NOT_AUTHORIZED ->
            "Chave do Google sem permissão" to "Confira se a chave tem o Navigation SDK ativado."
        NavigationApi.ErrorCode.LOCATION_PERMISSION_MISSING ->
            "Localização não permitida" to "Permita a localização precisa para navegar."
        NavigationApi.ErrorCode.NETWORK_ERROR ->
            "Sem conexão" to "Confira a internet e tente novamente."
        else -> "Não foi possível abrir a navegação" to "Tente novamente em instantes."
    }
    return NavigationPresentationState(statusMessage = message, statusDetail = detail, canRetry = true)
}

private fun routeErrorPresentation(status: Navigator.RouteStatus?): NavigationPresentationState {
    val detail = when (status) {
        Navigator.RouteStatus.NO_ROUTE_FOUND -> "Nenhum caminho de carro encontrado até esta parada."
        Navigator.RouteStatus.NETWORK_ERROR -> "Confira a conexão e tente novamente."
        Navigator.RouteStatus.LOCATION_DISABLED,
        Navigator.RouteStatus.LOCATION_UNKNOWN -> "Ative o GPS para calcular o trajeto a partir de você."
        Navigator.RouteStatus.QUOTA_CHECK_FAILED -> "A cota do Google para navegação foi atingida."
        Navigator.RouteStatus.WAYPOINT_ERROR,
        Navigator.RouteStatus.DUPLICATE_WAYPOINTS_ERROR -> "O endereço desta parada não pôde ser usado."
        else -> "Tente novamente em instantes."
    }
    return NavigationPresentationState(
        statusMessage = "Não foi possível calcular o trajeto",
        statusDetail = detail,
        canRetry = true
    )
}

private suspend fun <T> ListenableResultFuture<T>.await(): T? =
    suspendCancellableCoroutine { continuation ->
        setOnResultListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }
        continuation.invokeOnCancellation { cancel(false) }
    }

/** Repassa o ciclo de vida da tela para um MapView ou NavigationView. */
@Composable
private fun ForwardLifecycle(
    onStart: () -> Unit,
    onResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onDestroy: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> onStart()
                Lifecycle.Event.ON_RESUME -> onResume()
                Lifecycle.Event.ON_PAUSE -> onPause()
                Lifecycle.Event.ON_STOP -> onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            val current = lifecycle.currentState
            if (current.isAtLeast(Lifecycle.State.RESUMED)) onPause()
            if (current.isAtLeast(Lifecycle.State.STARTED)) onStop()
            onDestroy()
        }
    }
}

private fun Coordinate.toLatLng() = LatLng(latitude, longitude)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val markerIconCache = mutableMapOf<String, BitmapDescriptor>()

/** Marcador redondo com borda, no lugar dos circulos do mapa anterior. */
private fun circleMarker(
    context: Context,
    position: LatLng,
    fill: Color,
    radiusDp: Float,
    strokeDp: Float,
    stroke: Color = MinumColors.MapPinStroke
): MarkerOptions {
    val density = context.resources.displayMetrics.density
    val key = "${fill.toArgb()}-${stroke.toArgb()}-$radiusDp-$strokeDp-$density"
    val icon = markerIconCache.getOrPut(key) {
        val radiusPx = radiusDp * density
        val strokePx = strokeDp * density
        val size = ceil((radiusPx + strokePx) * 2).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = size / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = stroke.toArgb()
        canvas.drawCircle(center, center, radiusPx + strokePx, paint)
        paint.color = fill.toArgb()
        canvas.drawCircle(center, center, radiusPx, paint)
        BitmapDescriptorFactory.fromBitmap(bitmap)
    }
    return MarkerOptions().position(position).icon(icon).anchor(0.5f, 0.5f)
}
