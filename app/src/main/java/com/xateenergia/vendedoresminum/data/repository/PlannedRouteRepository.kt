package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.data.dao.PlannedRouteDao
import com.xateenergia.vendedoresminum.data.entities.PlannedRouteEntity
import com.xateenergia.vendedoresminum.data.entities.PlannedRouteStopEntity
import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.PlannedRouteStopSummary
import com.xateenergia.vendedoresminum.domain.model.PlannedRouteSummary
import com.xateenergia.vendedoresminum.domain.model.RouteHistoryStop
import com.xateenergia.vendedoresminum.domain.model.RouteHistorySummary
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Rotas planejadas guardadas no aparelho. O aparelho e a fonte de verdade: o
 * envio ao backend entra depois, pela fila de sincronizacao.
 */
@Singleton
class PlannedRouteRepository @Inject constructor(
    private val plannedRouteDao: PlannedRouteDao
) {
    fun observeSummaries(): Flow<List<PlannedRouteSummary>> = plannedRouteDao.observeSummaries()

    /** Rotas do historico, a partir das rotas guardadas no aparelho. */
    fun observeHistory(): Flow<List<RouteHistorySummary>> {
        return plannedRouteDao.observeSummaries().map { routes -> routes.map { it.toHistory() } }
    }

    fun observeHistoryStops(routeId: String): Flow<List<RouteHistoryStop>> {
        val localId = routeId.toLongOrNull() ?: return flowOf(emptyList())
        return plannedRouteDao.observeStopSummaries(localId).map { stops -> stops.map { it.toHistory() } }
    }

    fun observeStopSummaries(routeId: Long): Flow<List<PlannedRouteStopSummary>> {
        return plannedRouteDao.observeStopSummaries(routeId)
    }

    suspend fun saveRoute(route: PlannedRouteEntity, stops: List<PlannedRouteStopEntity>): Long {
        return plannedRouteDao.saveRoute(route, stops)
    }

    suspend fun updateRouteCompletionStatus(routeId: Long, isCompleted: Boolean, reason: String?) {
        plannedRouteDao.updateRouteCompletionStatus(routeId, isCompleted, reason)
    }

    suspend fun updateHistoryRouteCompletionStatus(routeId: String, isCompleted: Boolean, reason: String?) {
        val localId = routeId.toLongOrNull() ?: return
        updateRouteCompletionStatus(localId, isCompleted, reason)
    }

    suspend fun saveStopFeedback(
        routeId: Long,
        customer: Customer,
        wasVisited: Boolean,
        feedback: String,
        location: Coordinate
    ) {
        plannedRouteDao.updateStopFeedback(
            routeId = routeId,
            customerId = customer.id,
            visitStatus = if (wasVisited) "visited" else "not_visited",
            feedback = feedback,
            feedbackAt = System.currentTimeMillis(),
            feedbackLatitude = location.latitude,
            feedbackLongitude = location.longitude
        )
    }

    suspend fun updateRouteNavigationStatus(
        routeId: Long,
        status: String,
        isCompleted: Boolean = false,
        reason: String? = null
    ) {
        if (isCompleted || status in FINAL_STATUSES) {
            plannedRouteDao.updateRouteCompletionStatus(routeId, isCompleted, reason)
        }
    }

    suspend fun deleteAll() {
        plannedRouteDao.deleteAll()
    }

    private companion object {
        val FINAL_STATUSES = setOf("completed", "concluida", "not_completed", "nao realizada")
    }
}

internal fun PlannedRouteSummary.toHistory() = RouteHistorySummary(
    id = id.toString(),
    name = name,
    mainCustomerName = mainCustomerName,
    radiusKm = radiusKm,
    createdAt = createdAt,
    isCompleted = isCompleted,
    notCompletedReason = notCompletedReason,
    stopCount = stopCount,
    // "planned" deixa o vocabulario decidir pelo isCompleted e pelo motivo.
    status = "planned",
    distanceMeters = null,
    durationSeconds = null
)

internal fun PlannedRouteStopSummary.toHistory() = RouteHistoryStop(
    routeId = routeId.toString(),
    customerId = customerId.toString(),
    orderIndex = orderIndex,
    distanceMeters = distanceMeters,
    visitStatus = visitStatus,
    feedback = feedback,
    feedbackAt = feedbackAt,
    feedbackLatitude = feedbackLatitude,
    feedbackLongitude = feedbackLongitude,
    customerName = customerName,
    companyName = companyName,
    phone = phone
)
