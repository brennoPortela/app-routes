package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.SharedRouteAssignment
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Rotas atribuidas ao vendedor pelo backoffice. Elas chegam pelo backend
 * (fleet-routes-service), que ainda nao esta conectado: ate la a lista fica vazia
 * e o vendedor trabalha com as rotas guardadas no aparelho.
 */
@Singleton
class SharedRouteRepository @Inject constructor() {
    fun observeAssignedRoutes(): Flow<List<SharedRouteAssignment>> = flowOf(emptyList())

    @Suppress("UNUSED_PARAMETER")
    suspend fun getAssignedRoute(routeId: String): SharedRouteAssignment? = null
}
