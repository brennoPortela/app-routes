package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.RoadRoute
import com.xateenergia.vendedoresminum.domain.model.RouteInstruction
import com.xateenergia.vendedoresminum.domain.repository.DirectionsRepository
import com.xateenergia.vendedoresminum.utils.GeoUtils
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rota simulada, sem chamar nenhuma API: liga os pontos em linha reta e
 * estima distância e tempo. Serve para demonstrar o fluxo sem chave do
 * Google. Escolha com `ROUTES_PROVIDER=simulado` no `local.properties`.
 * Nunca use em produção: o caminho não segue as ruas.
 */
@Singleton
class SimulatedDirectionsRepository @Inject constructor() : DirectionsRepository {
    override val providerName: String = "Simulado"
    override val maxCoordinates: Int = RoutesApiCodec.MAX_COORDINATES

    override suspend fun getDrivingRoute(points: List<Coordinate>): RoadRoute = simulate(points)

    companion object {
        /** Ruas raramente são retas: aumenta a distância em linha reta em 30%. */
        const val DETOUR_FACTOR = 1.3

        /** Velocidade média urbana usada na estimativa, em m/s (30 km/h). */
        const val AVERAGE_SPEED_MPS = 30_000.0 / 3_600.0

        fun simulate(points: List<Coordinate>): RoadRoute {
            require(points.size >= 2) { "Selecione pelo menos dois pontos para calcular a rota." }
            require(points.size <= RoutesApiCodec.MAX_COORDINATES) {
                "A simulação aceita até ${RoutesApiCodec.MAX_COORDINATES} pontos por rota. Reduza a seleção."
            }
            val instructions = points.zipWithNext().mapIndexed { index, (from, to) ->
                val meters = GeoUtils.haversineDistanceMeters(from, to) * DETOUR_FACTOR
                val label = if (index == points.size - 2) "o destino" else "a parada ${index + 1}"
                RouteInstruction(
                    text = "Siga até $label (rota simulada)",
                    distanceMeters = meters,
                    durationSeconds = meters / AVERAGE_SPEED_MPS,
                    maneuverLocation = from
                )
            }
            return RoadRoute(
                points = points,
                distanceMeters = instructions.sumOf { it.distanceMeters },
                durationSeconds = instructions.sumOf { it.durationSeconds },
                instructions = instructions
            )
        }
    }
}
