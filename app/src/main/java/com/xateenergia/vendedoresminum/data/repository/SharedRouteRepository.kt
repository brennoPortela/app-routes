package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.SharedRouteAssignment
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Rotas atribuidas ao vendedor pelo backoffice. Elas chegam pelo backend
 * (fleet-routes-service), que ainda nao esta conectado.
 *
 * - APK de release: [NoSharedRouteRepository], lista vazia ate o backend existir.
 * - APK de debug: a rota do modo de teste aparece aqui como "Rota de teste",
 *   para o vendedor percorrer o fluxo de campo completo (check-in, check-out,
 *   fotos, ausencia) pela tela "Meu dia".
 */
interface SharedRouteRepository {
    fun observeAssignedRoutes(): Flow<List<SharedRouteAssignment>>

    suspend fun getAssignedRoute(routeId: String): SharedRouteAssignment?
}

/** Sem backend conectado: nenhuma rota atribuida. */
class NoSharedRouteRepository @Inject constructor() : SharedRouteRepository {
    override fun observeAssignedRoutes(): Flow<List<SharedRouteAssignment>> = flowOf(emptyList())

    override suspend fun getAssignedRoute(routeId: String): SharedRouteAssignment? = null
}
