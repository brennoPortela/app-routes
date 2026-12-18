package com.xateenergia.vendedoresminum.domain.repository

import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.RoadRoute

/**
 * Calcula a rota pelas ruas entre a origem, as paradas e o destino, na ordem
 * recebida. A ordem das paradas continua sendo decidida pelo app; o provedor
 * só traça o caminho.
 */
interface DirectionsRepository {
    /** Nome mostrado nas mensagens de erro, por exemplo "Google". */
    val providerName: String

    /** Quantidade máxima de pontos (origem + paradas + destino) por cálculo. */
    val maxCoordinates: Int

    suspend fun getDrivingRoute(points: List<Coordinate>): RoadRoute

    /** false quando falta configuracao (por exemplo, a chave do Google): o app segue sem a rota pelas ruas. */
    suspend fun isConfigured(): Boolean = true
}
