package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.SharedRouteAssignment
import com.xateenergia.vendedoresminum.domain.model.SharedRouteStop
import com.xateenergia.vendedoresminum.presentation.screens.devtools.DevToolsViewModel
import com.xateenergia.vendedoresminum.shared.field.FieldStopState
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * So no APK de debug: entrega a rota do modo de teste (Configuracoes -> Modo de
 * teste) como se fosse uma rota atribuida. Assim o vendedor abre "Meu dia ->
 * Rota de teste" e faz check-in, check-out, fotos e ausencia no fluxo real.
 *
 * O atendimento grava na mesma rota do banco do campo (mesmo ID de rota e de
 * parada), entao o modo de teste e a fila de envio mostram o resultado.
 */
class TestRouteSharedRouteRepository @Inject constructor(
    private val fieldVisitRepository: FieldVisitRepository
) : SharedRouteRepository {

    override fun observeAssignedRoutes(): Flow<List<SharedRouteAssignment>> =
        fieldVisitRepository.observeRoute(TEST_ROUTE_ID).map { stops -> listOfNotNull(stops.toAssignment()) }

    override suspend fun getAssignedRoute(routeId: String): SharedRouteAssignment? {
        if (routeId != TEST_ROUTE_ID) return null
        return fieldVisitRepository.observeRoute(TEST_ROUTE_ID).first().toAssignment()
    }

    private companion object {
        const val TEST_ROUTE_ID = DevToolsViewModel.TEST_ROUTE_ID
    }
}

internal fun List<FieldStopState>.toAssignment(): SharedRouteAssignment? {
    if (isEmpty()) return null
    val ordered = sortedWith(compareBy({ it.stop.order }, { it.stop.id }))
    val closed = ordered.count { it.progress.phase.isFinal }
    val started = ordered.any { it.progress.phase != StopPhase.PENDING }
    return SharedRouteAssignment(
        id = DevToolsViewModel.TEST_ROUTE_ID,
        name = "Rota de teste",
        sellerUid = "teste",
        notes = "Só no APK de debug. Sem servidor em Configurações, o envio é simulado.",
        status = when {
            closed == ordered.size -> "completed"
            started -> "in_progress"
            else -> "assigned"
        },
        stops = ordered.mapIndexed { index, state ->
            SharedRouteStop(
                id = state.stop.id,
                customer = Customer(
                    id = testCustomerId(state.stop.id),
                    name = state.stop.title,
                    address = state.stop.address,
                    latitude = state.stop.coordinate.latitude,
                    longitude = state.stop.coordinate.longitude,
                    phone = state.stop.phone,
                    notes = listOfNotNull(
                        state.stop.reference?.let { "Referência: $it" },
                        state.stop.meterCode?.let { "Medidor: $it" },
                        state.stop.consumptionKwh?.let { "Consumo: $it kWh" }
                    ).joinToString(" · ").ifBlank { null },
                    importedAt = 0L,
                    odooLeadId = state.stop.odooLeadId
                ),
                order = index + 1,
                status = when (state.progress.phase) {
                    StopPhase.VISITED -> "visited"
                    StopPhase.ABSENT -> "not_visited"
                    else -> "assigned"
                },
                feedback = state.progress.feedback,
                notVisitedReason = state.progress.reason?.wireValue
            )
        }
    )
}

/**
 * ID de cliente estavel e negativo (nao colide com os clientes do banco, que
 * sao positivos) a partir do ID da parada.
 */
internal fun testCustomerId(stopId: String): Long = -((stopId.hashCode().toLong() and 0x7FFFFFFFL) + 1L)
