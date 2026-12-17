package com.xateenergia.vendedoresminum.domain.model

/**
 * Rota exibida no historico do vendedor. Nesta etapa o historico vem das rotas
 * guardadas no aparelho; o envio ao backend entra pela fila de sincronizacao.
 */
data class RouteHistorySummary(
    val id: String,
    val name: String,
    val mainCustomerName: String?,
    val radiusKm: Double,
    val createdAt: Long,
    val isCompleted: Boolean,
    val notCompletedReason: String?,
    val stopCount: Int,
    val status: String,
    val distanceMeters: Double?,
    val durationSeconds: Double?
)

/** Dados de uma parada exibidos no historico da rota. */
data class RouteHistoryStop(
    val routeId: String,
    val customerId: String?,
    val orderIndex: Int,
    val distanceMeters: Double,
    val visitStatus: String,
    val feedback: String?,
    val feedbackAt: Long?,
    val feedbackLatitude: Double?,
    val feedbackLongitude: Double?,
    val customerName: String?,
    val companyName: String?,
    val phone: String?
)
