package com.xateenergia.vendedoresminum.presentation.screens.visit

import android.annotation.SuppressLint
import android.location.Location
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.xateenergia.vendedoresminum.data.repository.CustomerRepository
import com.xateenergia.vendedoresminum.data.repository.PlannedRouteRepository
import com.xateenergia.vendedoresminum.data.repository.SettingsRepository
import com.xateenergia.vendedoresminum.data.repository.SharedRouteRepository
import com.xateenergia.vendedoresminum.data.repository.VisitAttendanceRepository
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.PhotoResult
import com.xateenergia.vendedoresminum.shared.field.StopSyncState
import com.xateenergia.vendedoresminum.shared.navigation.StraightLine
import com.xateenergia.vendedoresminum.shared.route.RouteStop
import com.xateenergia.vendedoresminum.shared.visit.StopEvent
import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import com.xateenergia.vendedoresminum.shared.visit.StopTransition
import com.xateenergia.vendedoresminum.presentation.vocabulary.MinumFormat
import com.xateenergia.vendedoresminum.utils.PhotoCompressor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.xateenergia.vendedoresminum.shared.visit.VisitFeedbackRules
import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.CustomerFilters
import com.xateenergia.vendedoresminum.domain.model.NearbyCustomer
import com.xateenergia.vendedoresminum.domain.model.RouteInstruction
import com.xateenergia.vendedoresminum.domain.model.VisitAttendance
import com.xateenergia.vendedoresminum.domain.model.VisitAttendanceStatus
import com.xateenergia.vendedoresminum.domain.usecase.FindNearbyCustomersUseCase
import com.xateenergia.vendedoresminum.domain.repository.DirectionsRepository
import com.xateenergia.vendedoresminum.domain.usecase.OptimizeVisitOrderUseCase
import com.xateenergia.vendedoresminum.domain.usecase.SavePlannedRouteUseCase
import com.xateenergia.vendedoresminum.utils.GeoUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class VisitPlanningViewModel @Inject constructor(
    private val findNearbyCustomersUseCase: FindNearbyCustomersUseCase,
    private val optimizeVisitOrderUseCase: OptimizeVisitOrderUseCase,
    private val savePlannedRouteUseCase: SavePlannedRouteUseCase,
    private val directionsRepository: DirectionsRepository,
    private val customerRepository: CustomerRepository,
    private val plannedRouteRepository: PlannedRouteRepository,
    private val sharedRouteRepository: SharedRouteRepository,
    private val visitAttendanceRepository: VisitAttendanceRepository,
    private val settingsRepository: SettingsRepository,
    private val fusedLocationProviderClient: FusedLocationProviderClient,
    private val fieldVisitRepository: FieldVisitRepository
) : ViewModel() {

    private val _state = MutableStateFlow(VisitUiState())
    val state: StateFlow<VisitUiState> = _state

    private val customerQuery = MutableStateFlow("")
    private var searchJob: Job? = null
    private var roadRouteJob: Job? = null
    /** Pontos da ultima rota calculada pelo Google: a mesma rota nao e paga de novo. */
    private var lastRoadRouteCoordinates: List<Coordinate>? = null
    private var attendanceJob: Job? = null
    private var observedAttendanceRouteId: String? = null
    private var locationCallback: LocationCallback? = null
    private var routeTelemetrySession: RouteTelemetrySession? = null
    /** Check-in em gravacao: um segundo toque nao cria outro atendimento. */
    private var checkInInFlight = false

    init {
        viewModelScope.launch {
            val defaultRadius = settingsRepository.defaultRadiusKm.first()
            val onlyActive = settingsRepository.onlyActiveByDefault.first()
            _state.update { it.copy(radiusKm = defaultRadius, onlyActive = onlyActive) }
        }
        viewModelScope.launch {
            settingsRepository.mapMode.collect { mode ->
                _state.update { it.copy(mapMode = mode) }
            }
        }
        viewModelScope.launch {
            combine(
                customerRepository.observeSegments(),
                customerRepository.observeCities(),
                customerRepository.observeStates(),
                customerRepository.observeStatuses()
            ) { segments, cities, states, statuses ->
                FilterOptions(segments = segments, cities = cities, states = states, statuses = statuses)
            }.collect { options ->
                _state.update { it.copy(filterOptions = options) }
            }
        }
        viewModelScope.launch {
            customerQuery
                .flatMapLatest { query -> customerRepository.observeCustomers(query) }
                .collect { customers ->
                    _state.update { it.copy(customerSuggestions = customers.take(30)) }
                }
        }
    }

    // ========== AÇÕES ==========

    fun setManualLatitude(value: String) {
        _state.update { it.copy(manualLatitude = value) }
    }

    fun setManualLongitude(value: String) {
        _state.update { it.copy(manualLongitude = value) }
    }

    fun setCustomerSearchQuery(value: String) {
        customerQuery.value = value
        _state.update { it.copy(customerSearchQuery = value) }
    }

    fun applyManualCoordinate() {
        val latitude = _state.value.manualLatitude.parseCoordinate()
        val longitude = _state.value.manualLongitude.parseCoordinate()
        if (latitude == null || longitude == null || !GeoUtils.isValidCoordinate(latitude, longitude)) {
            showMessage("Informe latitude entre -90 e 90 e longitude entre -180 e 180.")
            return
        }
        setOrigin(Coordinate(latitude, longitude), "Coordenadas digitadas")
    }

    fun selectCustomerAsOrigin(customer: Customer) {
        setOrigin(customer.navigationCoordinate, customer.name)
    }

    fun setMapSelectedOrigin(coordinate: Coordinate) {
        setOrigin(coordinate, "Ponto selecionado no mapa")
    }

    @SuppressLint("MissingPermission")
    fun useCurrentLocation() {
        startLocationTracking()
        viewModelScope.launch {
            _state.update { it.copy(isLocating = true, message = null) }
            runCatching {
                fusedLocationProviderClient.lastLocation.await()
            }.onSuccess { location ->
                val here = location?.let { Coordinate(it.latitude, it.longitude) } ?: _state.value.currentLocation
                if (here == null) {
                    _state.update {
                        it.copy(isLocating = false, message = "Ainda não achamos sua posição. Confira se o GPS está ligado e tente de novo.")
                    }
                } else {
                    _state.update { it.copy(isLocating = false) }
                    setOrigin(here, "Localização atual")
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        isLocating = false,
                        message = throwable.userMessage("Não foi possível obter sua localização.")
                    )
                }
            }
        }
    }

    fun setRadiusKm(value: Double) {
        _state.update { it.copy(radiusKm = value) }
        refreshNearby()
    }

    fun setSegment(value: String?) {
        _state.update { it.copy(segment = value) }
        refreshNearby()
    }

    fun setCity(value: String?) {
        _state.update { it.copy(city = value) }
        refreshNearby()
    }

    fun setState(value: String?) {
        _state.update { it.copy(stateUf = value) }
        refreshNearby()
    }

    fun setStatus(value: String?) {
        _state.update { it.copy(status = value) }
        refreshNearby()
    }

    fun setOnlyWithPhone(value: Boolean) {
        _state.update { it.copy(onlyWithPhone = value) }
        refreshNearby()
    }

    fun setOnlyActive(value: Boolean) {
        _state.update { it.copy(onlyActive = value) }
        refreshNearby()
    }

    fun toggleCustomerSelection(customerId: Long) {
        _state.update { current ->
            val selected = if (customerId in current.selectedCustomerIds) {
                current.selectedCustomerIds - customerId
            } else {
                current.selectedCustomerIds + customerId
            }
            current.copy(selectedCustomerIds = selected).withOptimizedRoute()
        }
        refreshRoadRoute()
    }

    fun selectAllNearby() {
        _state.update { current ->
            current.copy(selectedCustomerIds = current.nearbyCustomers.map { it.customer.id }.toSet()).withOptimizedRoute()
        }
        refreshRoadRoute()
    }

    fun clearSelection() {
        roadRouteJob?.cancel()
        finishActiveRouteTelemetryIfNeeded()
        _state.update {
            it.copy(
                selectedCustomerIds = emptySet(),
                roadRoutePoints = emptyList(),
                roadRouteDistanceMeters = null,
                roadRouteDurationSeconds = null,
                routeInstructions = emptyList(),
                isNavigationActive = false,
                navigationWaypoints = emptyList(),
                isRouteLoading = false
            ).withOptimizedRoute()
        }
    }

    /** O vendedor negou a permissao: diz o que deixa de funcionar e como liberar. */
    fun onLocationPermissionDenied() {
        showMessage("Sem a localização não dá para fazer check-in. Libere em Ajustes do celular > Apps > Permissões.")
    }

    @SuppressLint("MissingPermission")
    fun startLocationTracking() {
        if (locationCallback != null) return

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .setMinUpdateDistanceMeters(5f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let(::updateCurrentLocation)
            }
        }

        locationCallback = callback
        try {
            fusedLocationProviderClient.requestLocationUpdates(request, callback, null)
        } catch (_: SecurityException) {
            locationCallback = null
            showMessage("Permita a localização para iniciar a navegação da rota.")
            return
        }
        viewModelScope.launch {
            runCatching { fusedLocationProviderClient.lastLocation.await() }
                .getOrNull()
                ?.let(::updateCurrentLocation)
        }
    }

    fun optimizeRoute() {
        _state.update { it.withOptimizedRoute() }
        refreshRoadRoute()
    }

    fun saveRoute() {
        val current = _state.value
        if (current.activeSharedRouteId != null) {
            showMessage("Esta rota foi atribuída pelo administrador e não precisa ser salva novamente.")
            return
        }
        val origin = current.origin
        if (origin == null) {
            showMessage("Defina o ponto de partida antes de salvar.")
            return
        }
        val orderedStops = current.optimizedStops.ifEmpty {
            optimizeVisitOrderUseCase(origin, current.nearbyCustomers.filter { it.customer.id in current.selectedCustomerIds })
        }
        if (orderedStops.isEmpty()) {
            showMessage("Selecione pelo menos um cliente próximo.")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, message = null) }
            try {
                val routeId = savePlannedRouteUseCase(
                    name = "Rota de ${MinumFormat.dateTime(System.currentTimeMillis())}",
                    mainCustomerName = current.originLabel,
                    origin = origin,
                    radiusKm = current.radiusKm,
                    orderedStops = orderedStops,
                    routeDistanceMeters = current.roadRouteDistanceMeters,
                    routeDurationSeconds = current.roadRouteDurationSeconds,
                    startLocation = current.currentLocation
                )
                _state.update {
                    it.copy(
                        activeRouteId = routeId,
                        optimizedStops = orderedStops,
                        stopVisitStatuses = emptyMap(),
                        navigationTargetCustomerId = null,
                        deferredNavigationCustomerIds = emptySet(),
                        showPendingStopsSheet = false,
                        attendancePanelMode = AttendancePanelMode.HIDDEN,
                        attendanceCustomerId = null,
                        activeAttendance = null,
                        attendanceHistoryByCustomer = emptyMap(),
                        savedFeedbackCustomerId = null,
                        isSaving = false,
                        message = "Rota salva com ${MinumFormat.count(orderedStops.size, "parada", "paradas")}."
                    ).startNavigationMode(orderedStops)
                }
                markNavigationStarted()
            } catch (throwable: Throwable) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        message = throwable.userMessage("Falha ao salvar rota.")
                    )
                }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    /** Carrega uma rota recebida do backoffice preservando a ordem definida pelo administrador. */
    fun loadSharedRoute(routeId: String) {
        if (_state.value.activeSharedRouteId == routeId) return
        finishActiveRouteTelemetryIfNeeded()
        attendanceJob?.cancel()
        attendanceJob = null
        observedAttendanceRouteId = null

        viewModelScope.launch {
            _state.update { it.copy(isRouteLoading = true, message = null) }
            runCatching { sharedRouteRepository.getAssignedRoute(routeId) }
                .onSuccess { assignment ->
                    if (assignment == null || assignment.stops.isEmpty()) {
                        _state.update {
                            it.copy(
                                isRouteLoading = false,
                                message = "Esta rota compartilhada não está mais disponível."
                            )
                        }
                        return@onSuccess
                    }

                    val orderedStops = assignment.stops.sortedBy { it.order }.map { stop ->
                        NearbyCustomer(
                            customer = stop.customer,
                            distanceMeters = 0.0,
                            selected = true,
                            routeOrder = stop.order
                        )
                    }
                    val feedbackStatuses = assignment.stops.mapNotNull { stop ->
                        stop.status.takeIf { it == "visited" || it == "not_visited" }
                            ?.let { status -> stop.customer.id to status }
                    }.toMap()

                    _state.update {
                        it.copy(
                            activeRouteId = null,
                            activeSharedRouteId = assignment.id,
                            sharedRouteName = assignment.name,
                            sharedRouteDueDate = assignment.dueDate,
                            sharedRouteTargetCompletionPercent = assignment.targetCompletionPercent,
                            sharedRouteNotes = assignment.notes,
                            sharedRouteStatus = assignment.status,
                            sharedStopIds = assignment.stops.associate { stop -> stop.customer.id to stop.id },
                            origin = orderedStops.first().customer.navigationCoordinate,
                            originLabel = assignment.name,
                            nearbyCustomers = orderedStops,
                            selectedCustomerIds = orderedStops.map { item -> item.customer.id }.toSet(),
                            optimizedStops = orderedStops,
                            stopVisitStatuses = feedbackStatuses,
                            navigationTargetCustomerId = null,
                            deferredNavigationCustomerIds = emptySet(),
                            showPendingStopsSheet = false,
                            attendancePanelMode = AttendancePanelMode.HIDDEN,
                            attendanceCustomerId = null,
                            activeAttendance = null,
                            attendanceHistoryByCustomer = emptyMap(),
                            roadRoutePoints = emptyList(),
                            roadRouteDistanceMeters = assignment.estimatedDistanceMeters,
                            roadRouteDurationSeconds = assignment.estimatedDurationSeconds,
                            routeInstructions = emptyList(),
                            isRouteLoading = false,
                            isNavigationActive = false,
                            navigationWaypoints = emptyList(),
                            shouldAutoStartSharedRoute = true
                        )
                    }
                    // A tela solicita a permissao em tempo de execucao e so entao
                    // inicia o rastreamento. Evita SecurityException ao abrir uma
                    // rota compartilhada pela primeira vez em um aparelho.
                    refreshRoadRoute()
                    if (_state.value.currentLocation != null) {
                        startNavigation()
                    } else {
                        showMessage("Rota compartilhada carregada. Aguardando sua localização para iniciar a navegação.")
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(
                            isRouteLoading = false,
                            message = throwable.userMessage("Não foi possível carregar a rota compartilhada.")
                        )
                    }
                }
        }
    }

    // ========== MÉTODOS PRIVADOS ==========

    private fun setOrigin(coordinate: Coordinate, label: String) {
        finishActiveRouteTelemetryIfNeeded()
        _state.update {
            it.copy(
                origin = coordinate,
                originLabel = label,
                manualLatitude = coordinate.latitude.toString(),
                manualLongitude = coordinate.longitude.toString(),
                selectedCustomerIds = emptySet(),
                optimizedStops = emptyList(),
                roadRoutePoints = emptyList(),
                roadRouteDistanceMeters = null,
                roadRouteDurationSeconds = null,
                routeInstructions = emptyList(),
                isNavigationActive = false,
                navigationWaypoints = emptyList(),
                stopVisitStatuses = emptyMap(),
                navigationTargetCustomerId = null,
                deferredNavigationCustomerIds = emptySet(),
                showPendingStopsSheet = false,
                savedFeedbackCustomerId = null,
                isSavingStopFeedback = false,
                isRouteLoading = false
            )
        }
        refreshNearby()
    }

    private fun refreshNearby() {
        val current = _state.value
        val origin = current.origin ?: return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _state.update { it.copy(isSearching = true, message = null) }
            runCatching {
                findNearbyCustomersUseCase(origin, current.toFilters())
            }.onSuccess { nearby ->
                _state.update {
                    it.copy(
                        isSearching = false,
                        nearbyCustomers = nearby,
                        selectedCustomerIds = it.selectedCustomerIds.intersect(nearby.map { item -> item.customer.id }.toSet())
                    ).withOptimizedRoute()
                }
                refreshRoadRoute()
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        isSearching = false,
                        message = throwable.userMessage("Falha ao calcular clientes próximos.")
                    )
                }
            }
        }
    }

    private fun VisitUiState.toFilters(): CustomerFilters {
        return CustomerFilters(
            radiusKm = radiusKm,
            segment = segment,
            city = city,
            state = stateUf,
            status = status,
            onlyWithPhone = onlyWithPhone,
            onlyActive = onlyActive
        )
    }

    private fun VisitUiState.withOptimizedRoute(): VisitUiState {
        val origin = origin ?: return copy(optimizedStops = emptyList(), nearbyCustomers = nearbyCustomers.map { it.copy(routeOrder = null) })
        val selected = nearbyCustomers.filter { it.customer.id in selectedCustomerIds }
        val ordered = optimizeVisitOrderUseCase(origin, selected)
        val orderById = ordered.associate { it.customer.id to it.routeOrder }
        return copy(
            optimizedStops = ordered,
            nearbyCustomers = nearbyCustomers.map { item ->
                item.copy(routeOrder = orderById[item.customer.id])
            }
        )
    }

    private fun refreshRoadRoute() {
        val current = _state.value
        val origin = current.origin
        val orderedStops = current.optimizedStops

        roadRouteJob?.cancel()

        if (origin == null || orderedStops.isEmpty()) {
            _state.update {
                it.copy(
                    roadRoutePoints = emptyList(),
                    roadRouteDistanceMeters = null,
                    roadRouteDurationSeconds = null,
                    routeInstructions = emptyList(),
                    isNavigationActive = false,
                    navigationWaypoints = emptyList(),
                    isRouteLoading = false
                )
            }
            return
        }

        val routeCoordinates = if (current.activeSharedRouteId != null) {
            val start = current.currentLocation ?: origin
            listOf(start) + orderedStops.map { it.customer.navigationCoordinate }.dropWhile { it == start }
        } else {
            listOf(origin) + orderedStops.map { it.customer.navigationCoordinate }
        }
        if (routeCoordinates.size < 2) {
            _state.update {
                it.copy(
                    roadRoutePoints = emptyList(),
                    routeInstructions = emptyList(),
                    isRouteLoading = false
                )
            }
            return
        }
        if (routeCoordinates.size > directionsRepository.maxCoordinates) {
            _state.update {
                it.copy(
                    roadRoutePoints = emptyList(),
                    roadRouteDistanceMeters = null,
                    roadRouteDurationSeconds = null,
                    routeInstructions = emptyList(),
                    isNavigationActive = false,
                    navigationWaypoints = emptyList(),
                    isRouteLoading = false,
                    message = "O ${directionsRepository.providerName} calcula até ${directionsRepository.maxCoordinates} pontos por rota. " +
                        "Selecione no máximo ${directionsRepository.maxCoordinates - 1} clientes."
                )
            }
            return
        }

        roadRouteJob = viewModelScope.launch {
            if (!directionsRepository.isConfigured()) {
                // Sem chave do Google: nada de erro na tela; a rota segue a ordem
                // escolhida e a distancia aparece como "em linha reta".
                _state.update {
                    it.copy(
                        roadRoutePoints = emptyList(),
                        roadRouteDistanceMeters = null,
                        roadRouteDurationSeconds = null,
                        straightLineDistanceMeters = StraightLine.totalMeters(routeCoordinates),
                        routeInstructions = emptyList(),
                        isRouteLoading = false
                    )
                }
                return@launch
            }
            // Mesma rota ja calculada: nao chama o Google de novo (cota).
            if (routeCoordinates == lastRoadRouteCoordinates && _state.value.roadRoutePoints.isNotEmpty()) {
                _state.update { it.copy(isRouteLoading = false) }
                return@launch
            }
            _state.update { it.copy(isRouteLoading = true, message = null) }
            // Marcar varios clientes em sequencia cancela este job antes da chamada:
            // so a selecao final e calculada (cada chamada e cobrada).
            delay(ROAD_ROUTE_DEBOUNCE_MILLIS)
            runCatching {
                directionsRepository.getDrivingRoute(routeCoordinates)
            }.onSuccess { roadRoute ->
                lastRoadRouteCoordinates = routeCoordinates
                _state.update {
                    it.copy(
                        roadRoutePoints = roadRoute.points,
                        roadRouteDistanceMeters = roadRoute.distanceMeters,
                        roadRouteDurationSeconds = roadRoute.durationSeconds,
                        straightLineDistanceMeters = null,
                        routeInstructions = roadRoute.instructions,
                        isRouteLoading = false
                    )
                }
            }.onFailure { throwable ->
                // Calculo cancelado porque a selecao mudou: nao e erro para o vendedor.
                if (throwable is CancellationException) throw throwable
                lastRoadRouteCoordinates = null
                _state.update {
                    it.copy(
                        roadRoutePoints = emptyList(),
                        roadRouteDistanceMeters = null,
                        roadRouteDurationSeconds = null,
                        routeInstructions = emptyList(),
                        // O tracado e so desenho: a falha nao tira o vendedor da navegacao.
                        isRouteLoading = false,
                        message = throwable.userMessage("Não foi possível calcular a rota pelas ruas.")
                    )
                }
            }
        }
    }

    fun startNavigation() {
        val current = _state.value
        val origin = current.origin
        if (origin == null || current.optimizedStops.isEmpty()) {
            showMessage("Selecione pelo menos uma parada antes de iniciar.")
            return
        }
        if (current.activeSharedRouteId != null && current.currentLocation == null) {
            showMessage("Aguardando sua localização para iniciar a rota compartilhada.")
            return
        }
        if (current.pendingStops().isEmpty()) {
            showMessage("Todas as paradas desta rota já foram concluídas.")
            return
        }
        startLocationTracking()
        _state.update { it.copy(shouldAutoStartSharedRoute = false, message = null).startNavigationMode() }
        markNavigationStarted()
    }

    /**
     * Direciona para a proxima parada sem registrar um resultado artificial para
     * a parada atual. Ela continua na lista de pendencias para o vendedor voltar
     * quando for possivel atendê-la.
     */
    fun navigateToNextStop() {
        val current = _state.value
        if (!current.isNavigationActive) return
        val activeAttendance = current.activeAttendance
        if (activeAttendance?.isOpen == true) {
            showMessage(activeAttendance.pendingStepMessage("trocar de parada"))
            return
        }

        val currentTargetId = current.navigationTargetCustomerId
        val nextStop = current.nextAutomaticStop(afterCustomerId = currentTargetId)
        if (nextStop == null) {
            showMessage("Não há outra parada nova. Use Pendências para escolher um retorno.")
            return
        }

        _state.update { state ->
            val deferred = buildSet {
                addAll(state.deferredNavigationCustomerIds)
                currentTargetId
                    ?.takeIf { targetId -> state.stopVisitStatuses[targetId] != "visited" }
                    ?.let(::add)
            }
            state.withNavigationTarget(
                target = nextStop,
                deferredCustomerIds = deferred - nextStop.customer.id
            )
        }
    }

    /** Exibe as paradas que ainda precisam de um atendimento concluido. */
    fun showPendingStops() {
        val current = _state.value
        if (current.pendingStops().isEmpty()) {
            showMessage("Não há pendências nesta rota.")
            return
        }
        _state.update { it.copy(showPendingStopsSheet = true) }
    }

    fun dismissPendingStops() {
        _state.update { it.copy(showPendingStopsSheet = false) }
    }

    /** Permite retomar uma parada ignorada ou uma visita nao concluida. */
    fun navigateToPendingStop(customerId: Long) {
        val current = _state.value
        if (!current.isNavigationActive) return
        val activeAttendance = current.activeAttendance
        if (activeAttendance?.isOpen == true) {
            showMessage(activeAttendance.pendingStepMessage("trocar de parada"))
            return
        }
        val target = current.optimizedStops.firstOrNull { it.customer.id == customerId } ?: return
        if (current.stopVisitStatuses[customerId] == "visited") {
            showMessage("Esta parada já foi concluída.")
            return
        }

        _state.update { state ->
            val deferred = buildSet {
                addAll(state.deferredNavigationCustomerIds)
                state.navigationTargetCustomerId
                    ?.takeIf { targetId ->
                        targetId != customerId && state.stopVisitStatuses[targetId] != "visited"
                    }
                    ?.let(::add)
            }
            state.withNavigationTarget(
                target = target,
                deferredCustomerIds = deferred - customerId
            ).copy(showPendingStopsSheet = false)
        }
    }

    /**
     * O encerramento da navegacao sempre deixa uma situacao explicita no
     * historico. Com todas as paradas reportadas, a rota e concluida; caso
     * contrario, a interface solicita o motivo da nao realizacao.
     */
    fun requestNavigationFinish() {
        val current = _state.value
        if (!current.isNavigationActive || current.isFinishingNavigation) return
        val activeAttendance = current.activeAttendance
        if (activeAttendance?.isOpen == true) {
            _state.update {
                it.copy(
                    attendanceCustomerId = activeAttendance.customerId,
                    attendancePanelMode = activeAttendance.toPanelMode()
                )
            }
            showMessage(activeAttendance.pendingStepMessage("encerrar a rota"))
            return
        }

        val completedStops = current.completedStopCount()
        if (current.optimizedStops.isNotEmpty() && completedStops == current.optimizedStops.size) {
            finishNavigationWithStatus(isCompleted = true, reason = null)
        } else {
            _state.update { it.copy(showIncompleteRouteDialog = true) }
        }
    }

    fun dismissIncompleteRouteDialog() {
        if (_state.value.isFinishingNavigation) return
        _state.update { it.copy(showIncompleteRouteDialog = false) }
    }

    fun finishNavigationAsNotCompleted(reason: String) {
        val normalizedReason = reason.trim()
        if (normalizedReason.isBlank()) {
            showMessage("Informe o motivo para encerrar a rota como não realizada.")
            return
        }
        finishNavigationWithStatus(isCompleted = false, reason = normalizedReason)
    }

    private fun finishNavigationWithStatus(isCompleted: Boolean, reason: String?) {
        val current = _state.value
        val localRouteId = current.activeRouteId
        val sharedRouteId = current.activeSharedRouteId
        if (localRouteId == null && sharedRouteId == null) {
            showMessage("Não foi possível identificar a rota em andamento.")
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isFinishingNavigation = true,
                    showIncompleteRouteDialog = false,
                    message = null
                )
            }
            runCatching {
                // Rotas atribuidas pelo backoffice so existem com o backend; sem ele
                // o status vale para a rota guardada no aparelho.
                if (sharedRouteId == null) {
                    plannedRouteRepository.updateRouteNavigationStatus(
                        routeId = requireNotNull(localRouteId),
                        status = if (isCompleted) "completed" else "not_completed",
                        isCompleted = isCompleted,
                        reason = reason
                    )
                }
            }.onSuccess {
                finishActiveRouteTelemetryIfNeeded()
                attendanceJob?.cancel()
                attendanceJob = null
                observedAttendanceRouteId = null
                _state.update {
                    it.copy(
                        isNavigationActive = false,
                        navigationWaypoints = emptyList(),
                        navigationTargetCustomerId = null,
                        deferredNavigationCustomerIds = emptySet(),
                        showPendingStopsSheet = false,
                        attendancePanelMode = AttendancePanelMode.HIDDEN,
                        attendanceCustomerId = null,
                        activeAttendance = null,
                        sharedRouteStatus = if (isCompleted) "completed" else "not_completed",
                        isFinishingNavigation = false,
                        shouldNavigateToHistory = true,
                        message = if (isCompleted) "Rota realizada e salva no histórico." else "Rota salva como não realizada."
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        isFinishingNavigation = false,
                        message = throwable.userMessage("Não foi possível encerrar a rota. Tente novamente.")
                    )
                }
            }
        }
    }

    fun consumeHistoryNavigation() {
        _state.update { it.copy(shouldNavigateToHistory = false) }
    }

    /** Abre a etapa correta para qualquer cliente tocado no mapa, sem depender da ordem da rota. */
    fun openAttendance(customer: Customer) {
        val current = _state.value
        if (!current.isNavigationActive) {
            showMessage("Inicie a navegação para registrar um atendimento.")
            return
        }
        loadAttendanceExtras(current.activeAttendance?.let { active ->
            current.customerForAttendance(active.customerId)
        } ?: customer)

        val active = current.activeAttendance
        when {
            active != null && active.customerId != customer.id -> {
                _state.update {
                    it.copy(
                        attendanceCustomerId = active.customerId,
                        attendancePanelMode = active.toPanelMode()
                    )
                }
                showMessage(active.pendingStepMessage("iniciar outro atendimento"))
            }

            active != null -> {
                _state.update {
                    it.copy(
                        attendanceCustomerId = customer.id,
                        attendancePanelMode = active.toPanelMode()
                    )
                }
            }

            current.attendanceHistoryByCustomer[customer.id].orEmpty().isEmpty() -> {
                _state.update {
                    it.copy(
                        attendanceCustomerId = customer.id,
                        attendancePanelMode = AttendancePanelMode.PRE_CHECK_IN
                    )
                }
            }

            else -> {
                _state.update {
                    it.copy(
                        attendanceCustomerId = customer.id,
                        attendancePanelMode = AttendancePanelMode.RETURN_LIST
                    )
                }
            }
        }
    }

    fun closeAttendancePanel() {
        _state.update {
            it.copy(
                attendanceCustomerId = null,
                attendancePanelMode = AttendancePanelMode.HIDDEN
            )
        }
    }

    /** Cria o registro local antes de sincronizar para que o cronometro sobreviva ao fechamento do app. */
    fun startCustomerCheckIn(customer: Customer) {
        val current = _state.value
        val active = current.activeAttendance
        if (active != null) {
            openAttendance(customer)
            return
        }
        if (checkInInFlight) return
        val routeId = telemetryRouteId(current)
        val stopId = current.telemetryStopId(customer)
        val location = current.currentLocation
        if (routeId == null || stopId == null) {
            showMessage("Não foi possível identificar a parada desta rota.")
            return
        }
        if (location == null) {
            showMessage("Aguardando sua localização. Ative o GPS e tente novamente.")
            return
        }

        val now = System.currentTimeMillis()
        val attendance = VisitAttendance(
            id = UUID.randomUUID().toString(),
            routeId = routeId,
            stopId = stopId,
            customerId = customer.id,
            customerName = customer.name,
            status = VisitAttendanceStatus.IN_PROGRESS,
            checkInAt = now,
            checkInLocation = location,
            checkInAccuracyMeters = current.currentLocationAccuracyMeters,
            checkInDistanceToCustomerMeters = GeoUtils.haversineDistanceMeters(location, customer.coordinate),
            updatedAt = now
        )

        checkInInFlight = true
        viewModelScope.launch {
            val started = runCatching {
                // Primeiro a regra do campo: parada pulada volta para a rota; cliente
                // ausente abre uma nova tentativa; parada visitada recusa. Antes o check-in era gravado so no aparelho e
                // a visita nunca entrava na fila de envio.
                ensureFieldStop(_state.value, customer)?.let { (fieldRouteId, fieldStopId) ->
                    if (fieldVisitRepository.progressOf(fieldRouteId, fieldStopId).phase == StopPhase.SKIPPED) {
                        fieldVisitRepository.applyOrFail(fieldRouteId, fieldStopId, StopEvent.UndoSkip)
                    }
                    // O cronometro vem do horario gravado: sobrevive a fechar o app.
                    fieldVisitRepository.applyOrFail(fieldRouteId, fieldStopId, StopEvent.CheckIn(now))
                }
                visitAttendanceRepository.save(attendance)
            }
            checkInInFlight = false
            started.onFailure { throwable ->
                showMessage(throwable.userMessage("Não foi possível iniciar o check-in. Tente novamente."))
                return@launch
            }
            _state.update {
                it.copy(
                    activeAttendance = attendance,
                    attendanceCustomerId = customer.id,
                    attendancePanelMode = AttendancePanelMode.IN_PROGRESS,
                    message = null
                )
            }
            loadAttendanceExtras(customer)
        }
    }

    /** Fecha apenas o tempo de permanencia; o resultado e salvo na etapa seguinte. */
    fun checkoutActiveAttendance() {
        val current = _state.value
        val active = current.activeAttendance
        val location = current.currentLocation
        if (active == null) {
            showMessage("Nenhum atendimento está em andamento.")
            return
        }
        if (active.status == VisitAttendanceStatus.AWAITING_FEEDBACK) {
            _state.update { it.copy(attendancePanelMode = AttendancePanelMode.POST_CHECK_OUT) }
            return
        }
        if (location == null) {
            showMessage("Aguardando sua localização. Ative o GPS antes do check-out.")
            return
        }

        val now = System.currentTimeMillis()
        val checkedOut = active.copy(
            status = VisitAttendanceStatus.AWAITING_FEEDBACK,
            checkOutAt = now,
            checkOutLocation = location,
            checkOutAccuracyMeters = current.currentLocationAccuracyMeters,
            checkOutDistanceToCustomerMeters = current.optimizedStops
                .firstOrNull { it.customer.id == active.customerId }
                ?.let { stop -> GeoUtils.haversineDistanceMeters(location, stop.customer.coordinate) },
            visitDurationSeconds = ((now - active.checkInAt) / 1_000L).coerceAtLeast(0L),
            updatedAt = now
        )
        val customer = current.customerForAttendance(active.customerId) ?: run {
            showMessage("Não foi possível localizar os dados do cliente para o check-out.")
            return
        }

        viewModelScope.launch {
            runCatching { visitAttendanceRepository.save(checkedOut) }.onFailure { throwable ->
                showMessage(throwable.userMessage("Não foi possível salvar o check-out. Tente novamente."))
                return@launch
            }
            _state.update {
                it.copy(
                    activeAttendance = checkedOut,
                    attendanceCustomerId = checkedOut.customerId,
                    attendancePanelMode = AttendancePanelMode.POST_CHECK_OUT
                )
            }
        }
    }

    fun saveAttendanceOutcome(
        customer: Customer,
        wasVisited: Boolean,
        feedback: String,
        notVisitedReason: String?,
        commercialOutcome: String?,
        nextAction: String,
        nextActionDueDate: String
    ) {
        val current = _state.value
        val active = current.activeAttendance
        val normalizedFeedback = feedback.trim()
        val feedbackProblem = VisitFeedbackRules.check(normalizedFeedback).problem
        val normalizedNextAction = nextAction.trim().takeIf { it.isNotBlank() }
        val normalizedNextActionDate = nextActionDueDate.trim().takeIf { it.isNotBlank() }
        val normalizedNotVisitedReason = notVisitedReason?.trim()?.takeIf { it.isNotBlank() }
        val normalizedCommercialOutcome = commercialOutcome?.trim()?.takeIf { it.isNotBlank() }

        when {
            active == null || active.customerId != customer.id -> {
                showMessage("Inicie e finalize o check-out antes de salvar o atendimento.")
            }
            active.status != VisitAttendanceStatus.AWAITING_FEEDBACK -> {
                showMessage("Faça o check-out antes de informar o resultado da visita.")
            }
            feedbackProblem != null -> showMessage(feedbackProblem)
            normalizedNextActionDate != null && normalizedNextAction == null -> {
                showMessage("Descreva a próxima ação antes de informar uma data de retorno.")
            }
            normalizedNextActionDate != null && !NEXT_ACTION_DATE_REGEX.matches(normalizedNextActionDate) -> {
                showMessage("Use a data de retorno no formato AAAA-MM-DD.")
            }
            else -> {
                val completed = active.copy(
                    status = if (wasVisited) VisitAttendanceStatus.VISITED else VisitAttendanceStatus.NOT_VISITED,
                    feedback = normalizedFeedback,
                    notVisitedReason = normalizedNotVisitedReason,
                    commercialOutcome = normalizedCommercialOutcome,
                    nextAction = normalizedNextAction,
                    nextActionDueDate = normalizedNextActionDate,
                    updatedAt = System.currentTimeMillis()
                )
                viewModelScope.launch {
                    _state.update { it.copy(isSavingAttendance = true, message = null) }
                    runCatching {
                        visitAttendanceRepository.save(completed)
                    }.onSuccess {
                        _state.update { state ->
                            state.copy(
                                activeAttendance = null,
                                attendanceCustomerId = customer.id,
                                attendancePanelMode = AttendancePanelMode.RETURN_LIST,
                                isSavingAttendance = false,
                                stopVisitStatuses = state.stopVisitStatuses + (customer.id to completed.status.wireValue),
                                message = "Atendimento de ${customer.name} salvo."
                            ).advanceNavigationAfterAttendance(customer.id)
                        }
                    }.onFailure { throwable ->
                        _state.update {
                            it.copy(
                                isSavingAttendance = false,
                                message = throwable.userMessage("Não foi possível salvar o atendimento. Tente novamente.")
                            )
                        }
                    }
                }
            }
        }
    }

    fun saveStopFeedback(
        customer: Customer,
        wasVisited: Boolean,
        feedback: String,
        notVisitedReason: String?,
        commercialOutcome: String?,
        nextAction: String,
        nextActionDueDate: String
    ) {
        val current = _state.value
        val routeId = current.activeRouteId
        val location = current.currentLocation
        val feedbackProblem = VisitFeedbackRules.check(feedback).problem
        val normalizedNextAction = nextAction.trim().takeIf { it.isNotBlank() }
        val normalizedNextActionDate = nextActionDueDate.trim().takeIf { it.isNotBlank() }
        val normalizedNotVisitedReason = notVisitedReason?.trim()?.takeIf { it.isNotBlank() }
        val normalizedCommercialOutcome = commercialOutcome?.trim()?.takeIf { it.isNotBlank() }

        when {
            routeId == null && current.activeSharedRouteId == null -> {
                showMessage("Salve a rota antes de registrar uma visita.")
            }
            location == null -> showMessage("Aguardando sua localização. Ative o GPS e tente novamente.")
            feedbackProblem != null -> showMessage(feedbackProblem)
            normalizedNextActionDate != null && normalizedNextAction == null -> {
                showMessage("Descreva a próxima ação antes de informar uma data de retorno.")
            }
            normalizedNextActionDate != null && !NEXT_ACTION_DATE_REGEX.matches(normalizedNextActionDate) -> {
                showMessage("Use a data de retorno no formato AAAA-MM-DD.")
            }
            else -> {
                viewModelScope.launch {
                    _state.update { it.copy(isSavingStopFeedback = true, message = null) }
                    val sharedRouteId = current.activeSharedRouteId
                    runCatching {
                        if (sharedRouteId == null) {
                            plannedRouteRepository.saveStopFeedback(
                                routeId = requireNotNull(routeId),
                                customer = customer,
                                wasVisited = wasVisited,
                                feedback = feedback.trim(),
                                location = location
                            )
                        }
                    }.onSuccess {
                        _state.update { state ->
                            state.copy(
                                isSavingStopFeedback = false,
                                stopVisitStatuses = state.stopVisitStatuses + (
                                    customer.id to if (wasVisited) "visited" else "not_visited"
                                ),
                                savedFeedbackCustomerId = customer.id,
                                message = "Feedback de ${customer.name} salvo."
                            ).advanceNavigationAfterAttendance(customer.id)
                        }
                    }.onFailure { throwable ->
                        _state.update {
                            it.copy(
                                isSavingStopFeedback = false,
                                message = throwable.userMessage("Não foi possível salvar o feedback.")
                            )
                        }
                    }
                }
            }
        }
    }

    /** O check-in acontece no toque "Sim, visitei" e nao cria uma etapa extra na UI. */
    fun recordStopCheckIn(customer: Customer) {
        val current = _state.value
        if (customer.id in current.checkedInCustomerIds || current.currentLocation == null) return
        if (current.activeRouteId == null && current.activeSharedRouteId == null) return
        _state.update { it.copy(checkedInCustomerIds = it.checkedInCustomerIds + customer.id) }
    }

    fun consumeSavedFeedbackCustomer() {
        _state.update { it.copy(savedFeedbackCustomerId = null) }
    }

    private fun String.parseCoordinate(): Double? {
        return trim().replace(",", ".").toDoubleOrNull()
    }

    private fun showMessage(message: String) {
        _state.update { it.copy(message = message) }
    }

    private fun updateCurrentLocation(location: Location) {
        val shouldAutoStart = _state.value.shouldAutoStartSharedRoute
        val coordinate = Coordinate(location.latitude, location.longitude)
        val accuracyMeters = location.accuracy.takeIf { location.hasAccuracy() }
        _state.update {
            it.copy(
                currentLocation = coordinate,
                currentLocationAccuracyMeters = accuracyMeters
            )
        }
        if (_state.value.isNavigationActive) {
            trackRouteTelemetry(coordinate, accuracyMeters)
        }
        if (shouldAutoStart) {
            startNavigation()
        }
    }

    private fun markNavigationStarted() {
        observeAttendancesForActiveRoute(restoreOpenPanel = true)
        observeFieldSync()
        startRouteTelemetryIfPossible()
        val sharedRouteId = _state.value.activeSharedRouteId
        val localRouteId = _state.value.activeRouteId
        viewModelScope.launch {
            // A navegacao nao pode ser interrompida por uma falha ao gravar o status.
            runCatching {
                if (sharedRouteId == null && localRouteId != null) {
                    plannedRouteRepository.updateRouteNavigationStatus(localRouteId, "em andamento")
                }
            }.onFailure { throwable ->
                showMessage(
                    throwable.userMessage("A navegação foi iniciada, mas não foi possível atualizar o status da rota agora.")
                )
            }
        }
    }

    /** Inicia uma sessao somente quando existe GPS confiavel para registra-la. */
    private fun startRouteTelemetryIfPossible() {
        val current = _state.value
        if (!current.isNavigationActive) return
        val location = current.currentLocation ?: return
        val routeId = telemetryRouteId(current) ?: return
        if (routeTelemetrySession?.routeId == routeId) return

        val startedAt = System.currentTimeMillis()
        val session = RouteTelemetrySession(
            routeId = routeId,
            routeName = current.sharedRouteName ?: "Rota $routeId",
            startedAtMillis = startedAt,
            plannedDistanceMeters = current.roadRouteDistanceMeters,
            plannedDurationSeconds = current.roadRouteDurationSeconds,
            lastLocation = location,
            lastLocationAtMillis = startedAt,
            lastPersistedAtMillis = startedAt
        )
        routeTelemetrySession = session

        // O resumo da rota vai ao backend pela fila de sincronizacao (PR 03).
    }

    /**
     * Soma apenas deslocamentos plausiveis e envia um ponto de progresso no
     * maximo por minuto ou a cada 250 metros para conter custo e ruido de GPS.
     */
    private fun trackRouteTelemetry(location: Coordinate, accuracyMeters: Float?) {
        if (accuracyMeters != null && accuracyMeters > MAX_TELEMETRY_ACCURACY_METERS) return

        val previousSession = routeTelemetrySession
        startRouteTelemetryIfPossible()
        val session = routeTelemetrySession ?: return
        if (previousSession?.routeId != session.routeId) return

        val now = System.currentTimeMillis()
        val previousLocation = session.lastLocation ?: run {
            session.lastLocation = location
            session.lastLocationAtMillis = now
            return
        }
        val elapsedMillis = (now - session.lastLocationAtMillis).coerceAtLeast(0L)
        val segmentDistanceMeters = GeoUtils.haversineDistanceMeters(previousLocation, location)

        if (
            elapsedMillis in 1..MAX_TELEMETRY_INTERVAL_MILLIS &&
            segmentDistanceMeters <= MAX_TELEMETRY_SEGMENT_METERS
        ) {
            val elapsedSeconds = elapsedMillis / 1_000L
            if (segmentDistanceMeters >= MIN_MOVEMENT_DISTANCE_METERS) {
                session.actualDistanceMeters += segmentDistanceMeters
                session.movingDurationSeconds += elapsedSeconds
            } else {
                session.stoppedDurationSeconds += elapsedSeconds
            }
        }

        session.lastLocation = location
        session.lastLocationAtMillis = now
        session.locationSampleCount += 1
        // Chegada e saida agora sao registradas somente nos toques explicitos
        // de check-in e checkout. A telemetria continua medindo a rota toda.

        val shouldPersist =
            now - session.lastPersistedAtMillis >= TELEMETRY_PERSIST_INTERVAL_MILLIS ||
                session.actualDistanceMeters - session.lastPersistedDistanceMeters >= TELEMETRY_PERSIST_DISTANCE_METERS
        if (!shouldPersist) return

        session.lastPersistedAtMillis = now
        session.lastPersistedDistanceMeters = session.actualDistanceMeters
    }

    /** Fecha a sessao atual antes de trocar ou limpar a rota em exibicao. */
    private fun finishActiveRouteTelemetryIfNeeded() {
        // O resumo da sessao (distancia e tempos) vai ao backend pela fila de
        // sincronizacao a partir do PR 03; aqui a sessao so e encerrada.
        routeTelemetrySession = null
    }

    /** Mantem a gaveta recuperavel apos recriar a tela ou o processo Android. */
    private fun observeAttendancesForActiveRoute(restoreOpenPanel: Boolean) {
        val routeId = telemetryRouteId(_state.value) ?: return
        if (observedAttendanceRouteId == routeId) return

        attendanceJob?.cancel()
        observedAttendanceRouteId = routeId
        attendanceJob = viewModelScope.launch {
            visitAttendanceRepository.observeForRoute(routeId).collect { attendances ->
                _state.update { state ->
                    state.copy(
                        attendanceHistoryByCustomer = attendances.groupBy { it.customerId },
                        activeAttendance = attendances.firstOrNull { it.isOpen }
                    )
                }
            }
        }
        if (restoreOpenPanel) {
            viewModelScope.launch {
                val openAttendance = visitAttendanceRepository.findOpenForRoute(routeId) ?: return@launch
                _state.update {
                    it.copy(
                        activeAttendance = openAttendance,
                        attendanceCustomerId = openAttendance.customerId,
                        attendancePanelMode = openAttendance.toPanelMode()
                    )
                }
            }
        }
    }

    // ===== Atendimento em campo (ficha unica, rascunho, fotos, ausencia, pausa) =====

    private var fieldSyncJob: Job? = null

    /** Parada correspondente no banco do campo; null fora de uma rota ativa. */
    private fun fieldStopOf(current: VisitUiState, customer: Customer): Pair<String, String>? {
        val routeId = telemetryRouteId(current) ?: return null
        val stopId = current.telemetryStopId(customer) ?: return null
        return routeId to stopId
    }

    /** Garante a parada no banco do campo (a ordem e os dados vem da rota atual). */
    private suspend fun ensureFieldStop(current: VisitUiState, customer: Customer): Pair<String, String>? {
        val (routeId, stopId) = fieldStopOf(current, customer) ?: return null
        // Parada que ja veio com a rota (rota atribuida, rota de teste) fica como
        // esta: regravar aqui apagaria referencia, medidor e kWh.
        if (fieldVisitRepository.hasStop(routeId, stopId)) return routeId to stopId
        val order = current.optimizedStops.indexOfFirst { it.customer.id == customer.id }.let { if (it < 0) 0 else it + 1 }
        fieldVisitRepository.importRoute(
            routeId,
            listOf(
                RouteStop(
                    id = stopId,
                    order = order,
                    coordinate = customer.navigationCoordinate,
                    customerName = customer.name,
                    address = customer.address,
                    phone = customer.phone,
                    odooLeadId = customer.odooLeadId?.takeIf { it > 0L }
                )
            )
        )
        return routeId to stopId
    }

    /** Carrega o rascunho e as fotos da parada ao abrir a ficha. */
    private fun loadAttendanceExtras(customer: Customer) {
        val stop = fieldStopOf(_state.value, customer) ?: return
        viewModelScope.launch {
            val draft = fieldVisitRepository.draftOf(stop.first, stop.second)?.feedback.orEmpty()
            _state.update { it.copy(attendanceDraft = draft) }
        }
        observeAttendancePhotos(stop)
    }

    private var photosJob: Job? = null

    private fun observeAttendancePhotos(stop: Pair<String, String>) {
        photosJob?.cancel()
        photosJob = viewModelScope.launch {
            fieldVisitRepository.observePhotos(stop.first, stop.second).collect { photos ->
                _state.update { state ->
                    state.copy(attendancePhotos = photos.map { AttendancePhoto(it.id, it.filePath) })
                }
            }
        }
    }

    /** Autosave do texto da visita (digitado ou ditado). */
    fun onAttendanceDraftChange(customer: Customer, text: String) {
        _state.update { it.copy(attendanceDraft = text) }
        viewModelScope.launch {
            val stop = ensureFieldStop(_state.value, customer) ?: return@launch
            fieldVisitRepository.saveDraft(stop.first, stop.second, text)
        }
    }

    /** Foto tirada pela camera: comprime e guarda (ate 3 por parada). */
    fun addAttendancePhoto(customer: Customer, filePath: String) {
        viewModelScope.launch {
            val stop = ensureFieldStop(_state.value, customer)
            if (stop == null) {
                File(filePath).delete()
                return@launch
            }
            withContext(Dispatchers.IO) { PhotoCompressor.compressInPlace(File(filePath)) }
            when (fieldVisitRepository.addPhoto(stop.first, stop.second, filePath)) {
                is PhotoResult.Added -> Unit
                PhotoResult.LimitReached -> {
                    File(filePath).delete()
                    showMessage("Limite de ${FieldVisitRepository.MAX_PHOTOS} fotos por parada.")
                }
                PhotoResult.StopClosed -> {
                    File(filePath).delete()
                    showMessage("Esta parada já foi encerrada.")
                }
            }
        }
    }

    fun removeAttendancePhoto(photoId: String) {
        val photo = _state.value.attendancePhotos.firstOrNull { it.id == photoId } ?: return
        viewModelScope.launch {
            // Depois do check-out a foto ja esta no registro enviado: fica.
            if (fieldVisitRepository.removePhoto(photoId)) {
                withContext(Dispatchers.IO) { File(photo.filePath).delete() }
            } else {
                showMessage("Esta parada já foi encerrada; a foto foi mantida.")
            }
        }
    }

    /**
     * Check-out com o feedback em um toque: fecha o tempo de permanencia, salva o
     * atendimento, coloca na fila de envio e segue para a proxima parada.
     */
    fun completeVisit(customer: Customer, completion: VisitCompletion) {
        val current = _state.value
        val active = current.activeAttendance
        val feedback = completion.feedback.trim()
        val feedbackProblem = VisitFeedbackRules.check(feedback).problem
        val nextAction = completion.nextAction.trim().takeIf { it.isNotBlank() }
        val nextActionDate = completion.nextActionDueDate.trim().takeIf { it.isNotBlank() }
        when {
            active == null || active.customerId != customer.id -> {
                showMessage("Faça o check-in antes do check-out.")
                return
            }
            feedbackProblem != null -> {
                showMessage(feedbackProblem)
                return
            }
            nextActionDate != null && nextAction == null -> {
                showMessage("Descreva o próximo passo antes de informar a data de revisita.")
                return
            }
        }
        active!!
        val now = System.currentTimeMillis()
        val location = current.currentLocation
        val completed = active.copy(
            status = VisitAttendanceStatus.VISITED,
            checkOutAt = active.checkOutAt ?: now,
            checkOutLocation = active.checkOutLocation ?: location,
            checkOutAccuracyMeters = active.checkOutAccuracyMeters ?: current.currentLocationAccuracyMeters,
            checkOutDistanceToCustomerMeters = active.checkOutDistanceToCustomerMeters
                ?: location?.let { GeoUtils.haversineDistanceMeters(it, customer.coordinate) },
            visitDurationSeconds = active.visitDurationSeconds ?: ((now - active.checkInAt) / 1_000L).coerceAtLeast(0L),
            feedback = feedback,
            commercialOutcome = completion.commercialOutcome?.takeIf { it.isNotBlank() },
            nextAction = nextAction,
            nextActionDueDate = nextActionDate,
            updatedAt = now
        )
        finishAttendance(customer, completed) { routeId, stopId ->
            val phase = fieldVisitRepository.progressOf(routeId, stopId).phase
            if (phase == StopPhase.SKIPPED) {
                fieldVisitRepository.applyOrFail(routeId, stopId, StopEvent.UndoSkip)
            }
            if (phase != StopPhase.CHECKED_IN && phase != StopPhase.VISITED) {
                fieldVisitRepository.applyOrFail(routeId, stopId, StopEvent.CheckIn(active.checkInAt))
            }
            fieldVisitRepository.applyOrFail(routeId, stopId, StopEvent.CheckOut(feedback, completed.checkOutAt ?: now))
        }
    }

    /**
     * Ausencia (visita nao realizada): motivo obrigatorio, observacao opcional
     * ("Outro" exige texto) e nenhum cronometro.
     */
    fun markAbsent(customer: Customer, reason: StopReason, note: String?) {
        reason.problemWith(note)?.let { problem ->
            showMessage(problem)
            return
        }
        val current = _state.value
        val active = current.activeAttendance?.takeIf { it.customerId == customer.id }
        if (current.activeAttendance != null && active == null) {
            showMessage(current.activeAttendance.pendingStepMessage("registrar outra ausência"))
            return
        }
        val now = System.currentTimeMillis()
        val cleanNote = note?.trim()?.takeIf { it.isNotBlank() }
        val base = active ?: run {
            val routeId = telemetryRouteId(current)
            val stopId = current.telemetryStopId(customer)
            val location = current.currentLocation
            if (routeId == null || stopId == null) {
                showMessage("Não foi possível identificar a parada desta rota.")
                return
            }
            if (location == null) {
                showMessage("Aguardando sua localização. Ative o GPS e tente novamente.")
                return
            }
            VisitAttendance(
                id = UUID.randomUUID().toString(),
                routeId = routeId,
                stopId = stopId,
                customerId = customer.id,
                customerName = customer.name,
                status = VisitAttendanceStatus.NOT_VISITED,
                checkInAt = now,
                checkInLocation = location,
                checkInAccuracyMeters = current.currentLocationAccuracyMeters,
                checkInDistanceToCustomerMeters = GeoUtils.haversineDistanceMeters(location, customer.coordinate),
                updatedAt = now
            )
        }
        val absent = base.copy(
            status = VisitAttendanceStatus.NOT_VISITED,
            checkOutAt = now,
            // Ausencia nao tem permanencia.
            visitDurationSeconds = null,
            feedback = cleanNote ?: reason.label,
            notVisitedReason = reason.wireValue,
            updatedAt = now
        )
        finishAttendance(customer, absent) { routeId, stopId ->
            if (fieldVisitRepository.progressOf(routeId, stopId).phase == StopPhase.SKIPPED) {
                fieldVisitRepository.applyOrFail(routeId, stopId, StopEvent.UndoSkip)
            }
            fieldVisitRepository.applyOrFail(routeId, stopId, StopEvent.MarkAbsent(reason, cleanNote, now))
        }
    }

    private fun finishAttendance(
        customer: Customer,
        attendance: VisitAttendance,
        recordInField: suspend (routeId: String, stopId: String) -> Unit
    ) {
        // Duplo toque em check-out/ausencia: o segundo e ignorado (marcado antes
        // de qualquer espera, entao nao ha corrida).
        if (_state.value.isSavingAttendance) return
        _state.update { it.copy(isSavingAttendance = true, message = null) }
        viewModelScope.launch {
            runCatching {
                // Primeiro a regra do campo (que poe na fila de envio). Se ela
                // recusar, nada e gravado e o vendedor ve o motivo.
                val fieldStop = ensureFieldStop(_state.value, customer)
                fieldStop?.let { (routeId, stopId) -> recordInField(routeId, stopId) }
                visitAttendanceRepository.save(attendance)
                fieldStop != null
            }.onSuccess { queued ->
                photosJob?.cancel()
                _state.update { state ->
                    val advanced = state.copy(
                        activeAttendance = null,
                        attendanceCustomerId = null,
                        attendancePanelMode = AttendancePanelMode.HIDDEN,
                        attendanceDraft = "",
                        attendancePhotos = emptyList(),
                        isSavingAttendance = false,
                        stopVisitStatuses = state.stopVisitStatuses + (customer.id to attendance.status.wireValue)
                    ).advanceNavigationAfterAttendance(customer.id)
                    val nextName = advanced.optimizedStops
                        .firstOrNull { it.customer.id == advanced.navigationTargetCustomerId }
                        ?.customer?.name
                    advanced.copy(
                        message = buildString {
                            append("Atendimento de ${customer.name} salvo")
                            append(if (queued) " (pendente de envio)." else " no aparelho.")
                            append(
                                when {
                                    nextName != null -> " Próxima parada: $nextName."
                                    advanced.pendingStops().isNotEmpty() -> " Restam paradas em Pendências."
                                    else -> " Não há outra parada pendente."
                                }
                            )
                        }
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        isSavingAttendance = false,
                        message = throwable.userMessage("Não foi possível salvar o atendimento. Tente novamente.")
                    )
                }
            }
        }
    }

    /** Pular a parada atual pede um motivo; durante o check-in nao da para pular. */
    fun skipCurrentStop(reason: StopReason, note: String?) {
        val current = _state.value
        reason.problemWith(note)?.let { problem ->
            showMessage(problem)
            return
        }
        if (current.activeAttendance?.isOpen == true) {
            showMessage("Faça o check-out ou registre a ausência antes de pular.")
            return
        }
        val target = current.optimizedStops
            .firstOrNull { it.customer.id == current.navigationTargetCustomerId }
            ?.customer ?: return
        if (current.nextAutomaticStop(afterCustomerId = target.id) == null) {
            showMessage("Não há outra parada nova. Use Pendências para escolher um retorno.")
            return
        }
        navigateToNextStop()
        viewModelScope.launch {
            val stop = ensureFieldStop(_state.value, target) ?: return@launch
            fieldVisitRepository.apply(stop.first, stop.second, StopEvent.Skip(reason, note?.trim()))
        }
    }

    /** Pausa a rota (para a navegacao e a cobranca); so fora do check-in. */
    fun pauseRoute() {
        val active = _state.value.activeAttendance
        if (active?.status == VisitAttendanceStatus.IN_PROGRESS) {
            showMessage("Faça o check-out ou registre a ausência antes de pausar a rota.")
            return
        }
        _state.update { it.copy(isRoutePaused = true) }
    }

    fun resumeRoute() {
        _state.update { it.copy(isRoutePaused = false) }
    }

    /** Situacao de envio de cada parada da rota ativa (rascunho, pendente, enviado). */
    private fun observeFieldSync() {
        val routeId = telemetryRouteId(_state.value) ?: return
        fieldSyncJob?.cancel()
        fieldSyncJob = viewModelScope.launch {
            fieldVisitRepository.observeRoute(routeId).collect { fieldStops ->
                _state.update { state ->
                    val byStopId = fieldStops.associate { it.stop.id to it.sync }
                    state.copy(
                        stopSyncStates = state.optimizedStops.mapNotNull { stop ->
                            val stopId = state.telemetryStopId(stop.customer) ?: return@mapNotNull null
                            byStopId[stopId]?.let { stop.customer.id to it }
                        }.toMap()
                    )
                }
            }
        }
    }

    private fun telemetryRouteId(current: VisitUiState): String? {
        return current.activeSharedRouteId
            ?: current.activeRouteId?.let { "local_$it" }
    }

    override fun onCleared() {
        attendanceJob?.cancel()
        locationCallback?.let { fusedLocationProviderClient.removeLocationUpdates(it) }
        locationCallback = null
        super.onCleared()
    }
}

private fun VisitUiState.startNavigationMode(
    orderedStops: List<NearbyCustomer> = optimizedStops
): VisitUiState {
    if (orderedStops.isEmpty()) return this
    val existingTarget = navigationTargetCustomerId
        ?.let { customerId -> orderedStops.firstOrNull { it.customer.id == customerId } }
        ?.takeIf { stopVisitStatuses[it.customer.id] != "visited" }
    return withNavigationTarget(existingTarget ?: nextAutomaticStop())
}

/**
 * Mantem o SDK de navegacao com apenas um destino operacional por vez. Assim,
 * apos o feedback, o Navigation SDK recebe uma rota nova a partir do GPS atual e nao
 * tenta continuar guiando o vendedor para a primeira parada da lista antiga.
 */
private fun VisitUiState.withNavigationTarget(
    target: NearbyCustomer?,
    deferredCustomerIds: Set<Long> = deferredNavigationCustomerIds
): VisitUiState {
    val plannedOrigin = origin
    if (target == null || plannedOrigin == null) {
        return copy(
            isNavigationActive = true,
            navigationTargetCustomerId = null,
            deferredNavigationCustomerIds = deferredCustomerIds,
            navigationWaypoints = emptyList()
        )
    }
    // Durante a navegacao, o ponto de partida e sempre o GPS mais recente.
    // A origem planejada serve apenas de alternativa enquanto o aparelho ainda
    // nao entregou uma localizacao confiavel.
    val start = currentLocation ?: plannedOrigin
    return copy(
        isNavigationActive = true,
        navigationTargetCustomerId = target.customer.id,
        deferredNavigationCustomerIds = deferredCustomerIds,
        navigationWaypoints = listOf(start, target.customer.navigationCoordinate)
    )
}

/** Aplica o evento do campo; recusa da regra vira erro com a mensagem para o vendedor. */
private suspend fun com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository.applyOrFail(
    routeId: String,
    stopId: String,
    event: StopEvent
) {
    val transition = apply(routeId, stopId, event)
    if (transition is StopTransition.Rejected) throw FieldRuleRejected(transition.message)
}

/** Recusa de uma regra do campo; a mensagem ja esta pronta para o vendedor. */
private class FieldRuleRejected(message: String) : IllegalStateException(message)

/** So mostra a mensagem do erro quando ela foi escrita para o vendedor; o detalhe tecnico vai para o log. */
private fun Throwable.userMessage(fallback: String): String {
    if (this is FieldRuleRejected) return message ?: fallback
    Log.w("VisitPlanning", fallback, this)
    return fallback
}

/** Todas as paradas sem visita concluida, inclusive retornos necessarios. */
fun VisitUiState.pendingStops(): List<NearbyCustomer> {
    return optimizedStops.filter { stop -> stopVisitStatuses[stop.customer.id] != "visited" }
}

/**
 * A sequencia automatica inclui apenas clientes ainda sem desfecho. Clientes
 * marcados como nao visitados ficam disponiveis na lista de pendencias para
 * uma nova tentativa, sem bloquear o restante do roteiro.
 */
private fun VisitUiState.nextAutomaticStop(afterCustomerId: Long? = null): NearbyCustomer? {
    val automaticStops = optimizedStops.filter { stop ->
        stopVisitStatuses[stop.customer.id] == null &&
            stop.customer.id !in deferredNavigationCustomerIds
    }
    if (automaticStops.isEmpty()) return null
    if (afterCustomerId == null) return automaticStops.first()

    val currentIndex = automaticStops.indexOfFirst { it.customer.id == afterCustomerId }
    return if (currentIndex >= 0) {
        automaticStops.drop(currentIndex + 1).firstOrNull()
            ?: automaticStops.firstOrNull { it.customer.id != afterCustomerId }
    } else {
        automaticStops.first()
    }
}

private fun VisitUiState.advanceNavigationAfterAttendance(customerId: Long): VisitUiState {
    val nextStop = nextAutomaticStop(afterCustomerId = customerId)
    return withNavigationTarget(
        target = nextStop,
        deferredCustomerIds = deferredNavigationCustomerIds - customerId
    )
}

private fun VisitUiState.telemetryStopId(customer: Customer): String? {
    return if (activeSharedRouteId != null) {
        sharedStopIds[customer.id]
    } else {
        customer.externalId?.takeIf { it.isNotBlank() } ?: customer.id.toString()
    }
}

private fun VisitUiState.customerForAttendance(customerId: Long): Customer? {
    return optimizedStops.firstOrNull { it.customer.id == customerId }?.customer
        ?: nearbyCustomers.firstOrNull { it.customer.id == customerId }?.customer
}

private fun VisitAttendance.toPanelMode(): AttendancePanelMode {
    return when (status) {
        VisitAttendanceStatus.IN_PROGRESS -> AttendancePanelMode.IN_PROGRESS
        VisitAttendanceStatus.AWAITING_FEEDBACK -> AttendancePanelMode.POST_CHECK_OUT
        VisitAttendanceStatus.VISITED,
        VisitAttendanceStatus.NOT_VISITED -> AttendancePanelMode.RETURN_LIST
    }
}

/**
 * O que falta para liberar o vendedor: o checkout, ou, depois dele,
 * o texto de como foi a visita.
 */
private fun VisitAttendance.pendingStepMessage(action: String): String {
    return if (status == VisitAttendanceStatus.AWAITING_FEEDBACK) {
        "Preencha como foi a visita de $customerName antes de $action."
    } else {
        "Faça o check-out de $customerName antes de $action."
    }
}
private const val MAX_TELEMETRY_ACCURACY_METERS = 75f
/** Espera a selecao de clientes parar antes de pedir a rota ao Google. */
private const val ROAD_ROUTE_DEBOUNCE_MILLIS = 800L
private const val MAX_TELEMETRY_INTERVAL_MILLIS = 120_000L
private const val MAX_TELEMETRY_SEGMENT_METERS = 2_000.0
private const val MIN_MOVEMENT_DISTANCE_METERS = 10.0
private const val TELEMETRY_PERSIST_INTERVAL_MILLIS = 60_000L
private const val TELEMETRY_PERSIST_DISTANCE_METERS = 250.0
private val NEXT_ACTION_DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")

/** Estado local da sessao de navegacao (distancia e tempos medidos no aparelho). */
private data class RouteTelemetrySession(
    val routeId: String,
    val routeName: String,
    val startedAtMillis: Long,
    val plannedDistanceMeters: Double?,
    val plannedDurationSeconds: Double?,
    var lastLocation: Coordinate? = null,
    var lastLocationAtMillis: Long = startedAtMillis,
    var actualDistanceMeters: Double = 0.0,
    var movingDurationSeconds: Long = 0L,
    var stoppedDurationSeconds: Long = 0L,
    var locationSampleCount: Int = 1,
    var lastPersistedAtMillis: Long = startedAtMillis,
    var lastPersistedDistanceMeters: Double = 0.0
)

data class VisitUiState(
    val activeRouteId: Long? = null,
    val activeSharedRouteId: String? = null,
    val sharedRouteName: String? = null,
    val sharedRouteDueDate: String? = null,
    val sharedRouteTargetCompletionPercent: Int? = null,
    val sharedRouteNotes: String? = null,
    val sharedRouteStatus: String? = null,
    val sharedStopIds: Map<Long, String> = emptyMap(),
    val shouldAutoStartSharedRoute: Boolean = false,
    val origin: Coordinate? = null,
    val originLabel: String = "Escolha uma opção abaixo",
    val manualLatitude: String = "",
    val manualLongitude: String = "",
    val customerSearchQuery: String = "",
    val customerSuggestions: List<Customer> = emptyList(),
    val radiusKm: Double = 5.0,
    val segment: String? = null,
    val city: String? = null,
    val stateUf: String? = null,
    val status: String? = null,
    val onlyWithPhone: Boolean = false,
    val onlyActive: Boolean = true,
    val mapMode: String = "NORMAL",
    val filterOptions: FilterOptions = FilterOptions(),
    val nearbyCustomers: List<NearbyCustomer> = emptyList(),
    val selectedCustomerIds: Set<Long> = emptySet(),
    val optimizedStops: List<NearbyCustomer> = emptyList(),
    val currentLocation: Coordinate? = null,
    val currentLocationAccuracyMeters: Float? = null,
    val roadRoutePoints: List<Coordinate> = emptyList(),
    val roadRouteDistanceMeters: Double? = null,
    val roadRouteDurationSeconds: Double? = null,
    /** Sem a Routes API (sem chave): soma dos trechos em linha reta, na ordem da rota. */
    val straightLineDistanceMeters: Double? = null,
    /** Rascunho do texto da visita, salvo no aparelho a cada pausa na digitacao. */
    val attendanceDraft: String = "",
    val attendancePhotos: List<AttendancePhoto> = emptyList(),
    val isRoutePaused: Boolean = false,
    val stopSyncStates: Map<Long, StopSyncState> = emptyMap(),
    val routeInstructions: List<RouteInstruction> = emptyList(),
    val isNavigationActive: Boolean = false,
    val navigationWaypoints: List<Coordinate> = emptyList(),
    val navigationTargetCustomerId: Long? = null,
    val deferredNavigationCustomerIds: Set<Long> = emptySet(),
    val showPendingStopsSheet: Boolean = false,
    val stopVisitStatuses: Map<Long, String> = emptyMap(),
    val attendancePanelMode: AttendancePanelMode = AttendancePanelMode.HIDDEN,
    val attendanceCustomerId: Long? = null,
    val activeAttendance: VisitAttendance? = null,
    val attendanceHistoryByCustomer: Map<Long, List<VisitAttendance>> = emptyMap(),
    val isSavingAttendance: Boolean = false,
    val checkedInCustomerIds: Set<Long> = emptySet(),
    val isSavingStopFeedback: Boolean = false,
    val isFinishingNavigation: Boolean = false,
    val showIncompleteRouteDialog: Boolean = false,
    val shouldNavigateToHistory: Boolean = false,
    val savedFeedbackCustomerId: Long? = null,
    val isSearching: Boolean = false,
    val isLocating: Boolean = false,
    val isSaving: Boolean = false,
    val isRouteLoading: Boolean = false,
    val message: String? = null
)

/** A parada em navegacao ja tem desfecho (visita ou ausencia)? Entao "Proxima" nao pede motivo. */
fun VisitUiState.currentTargetHasOutcome(): Boolean =
    navigationTargetCustomerId?.let { stopVisitStatuses[it] != null } ?: true

/** Cliente com check-in aberto: a ficha dele precisa ser alcancavel de qualquer lugar da navegacao. */
fun VisitUiState.openAttendanceCustomer(): Customer? =
    activeAttendance?.takeIf { it.isOpen }?.let { open ->
        optimizedStops.firstOrNull { it.customer.id == open.customerId }?.customer
    }

/** Apenas uma visita concluida conta para encerrar a rota como realizada. */
fun VisitUiState.completedStopCount(): Int {
    return optimizedStops.count { stop ->
        stopVisitStatuses[stop.customer.id] == "visited"
    }
}

data class FilterOptions(
    val segments: List<String> = emptyList(),
    val cities: List<String> = emptyList(),
    val states: List<String> = emptyList(),
    val statuses: List<String> = emptyList()
)
