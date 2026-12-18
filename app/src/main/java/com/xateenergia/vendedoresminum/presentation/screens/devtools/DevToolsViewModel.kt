package com.xateenergia.vendedoresminum.presentation.screens.devtools

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xateenergia.vendedoresminum.data.sync.SyncTestSettings
import com.xateenergia.vendedoresminum.shared.field.FieldStopState
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.OutboxProcessor
import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import com.xateenergia.vendedoresminum.shared.geo.CoordinateParser
import com.xateenergia.vendedoresminum.shared.geo.isPlausible
import com.xateenergia.vendedoresminum.shared.location.LocationProvider
import com.xateenergia.vendedoresminum.shared.route.RouteImport
import com.xateenergia.vendedoresminum.shared.route.RouteImportResult
import com.xateenergia.vendedoresminum.shared.route.RouteStop
import com.xateenergia.vendedoresminum.shared.visit.StopEvent
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import com.xateenergia.vendedoresminum.shared.visit.StopTransition
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

data class DevToolsUiState(
    val stops: List<FieldStopState> = emptyList(),
    val simulateFailure: Boolean = false,
    val pastedCoordinate: String = "",
    val isBusy: Boolean = false,
    val message: String? = null
)

/**
 * Modo de teste (so no APK de debug): monta uma rota de teste separada, cria
 * paradas onde o testador esta ou por coordenadas coladas, e exercita a fila
 * de envio simulada, inclusive com falha.
 */
@HiltViewModel
class DevToolsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: FieldVisitRepository,
    private val processor: OutboxProcessor,
    private val locationProvider: LocationProvider,
    private val syncTestSettings: SyncTestSettings
) : ViewModel() {

    private val local = MutableStateFlow(DevToolsUiState())

    val state: StateFlow<DevToolsUiState> = combine(
        local,
        repository.observeRoute(TEST_ROUTE_ID),
        syncTestSettings.simulateFailure
    ) { current, stops, simulateFailure ->
        current.copy(stops = stops, simulateFailure = simulateFailure)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DevToolsUiState())

    fun loadSampleRoute() = runBusy {
        val text = try {
            context.assets.open(SAMPLE_ASSET).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            return@runBusy "Arquivo de exemplo não encontrado neste APK"
        }
        when (val result = RouteImport.parse(text)) {
            is RouteImportResult.Invalid -> result.message
            is RouteImportResult.Success -> {
                repository.importRoute(TEST_ROUTE_ID, result.route.stops)
                val rejected = result.route.rejected.joinToString { "parada ${it.position}: ${it.reason}" }
                buildString {
                    append("${result.route.stops.size} paradas carregadas")
                    if (rejected.isNotEmpty()) append(". Recusadas: $rejected")
                }
            }
        }
    }

    fun addStopAtCurrentLocation() = runBusy {
        val location = try {
            locationProvider.getCurrentLocation()
        } catch (e: SecurityException) {
            null
        }
        if (location == null) {
            "Sem localização. Permita o GPS ou cole as coordenadas."
        } else {
            val coordinate = Coordinate(location.latitude, location.longitude)
            if (coordinate.isPlausible()) addStop(coordinate) else "O GPS devolveu um ponto inválido"
        }
    }

    fun onPastedCoordinateChange(value: String) {
        local.value = local.value.copy(pastedCoordinate = value)
    }

    fun addStopFromPastedCoordinate() = runBusy {
        val coordinate = CoordinateParser.parse(local.value.pastedCoordinate)
        if (coordinate == null) {
            "Coordenada não reconhecida. Exemplo: -3.7319, -38.5267"
        } else {
            local.value = local.value.copy(pastedCoordinate = "")
            addStop(coordinate)
        }
    }

    fun setSimulateFailure(enabled: Boolean) = syncTestSettings.setSimulateFailure(enabled)

    fun sendNow() = runBusy {
        val result = processor.runOnce()
        "Enviados: ${result.delivered}. Com falha: ${result.failed}."
    }

    fun markAbsent(stopId: String) = runBusy {
        val event = StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, note = null, atMillis = System.currentTimeMillis())
        when (val transition = repository.apply(TEST_ROUTE_ID, stopId, event)) {
            is StopTransition.Rejected -> transition.message
            else -> "Ausência registrada e colocada na fila"
        }
    }

    fun clearMessage() {
        local.value = local.value.copy(message = null)
    }

    private suspend fun addStop(coordinate: Coordinate): String {
        val nextOrder = (state.value.stops.maxOfOrNull { it.stop.order } ?: 0) + 1
        repository.importRoute(
            TEST_ROUTE_ID,
            listOf(RouteStop(id = "local-${System.currentTimeMillis()}", order = nextOrder, coordinate = coordinate))
        )
        return "Parada $nextOrder criada (sem nome, endereço e telefone)"
    }

    private fun runBusy(block: suspend () -> String) {
        if (local.value.isBusy) return
        local.value = local.value.copy(isBusy = true)
        viewModelScope.launch {
            val message = try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                "Erro: ${e.message ?: e::class.simpleName}"
            }
            local.value = local.value.copy(isBusy = false, message = message)
        }
    }

    companion object {
        const val TEST_ROUTE_ID = "rota-teste"
        private const val SAMPLE_ASSET = "rota_exemplo.json"
    }
}
