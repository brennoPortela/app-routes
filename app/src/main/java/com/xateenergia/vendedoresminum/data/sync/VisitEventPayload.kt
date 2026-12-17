package com.xateenergia.vendedoresminum.data.sync

import com.xateenergia.vendedoresminum.domain.model.VisitEventDraft
import com.xateenergia.vendedoresminum.domain.model.VisitEventType

/**
 * Corpo de um evento de visita para a fila de sincronizacao. Eventos sao
 * append-only: o historico de uma visita nunca e substituido pelo proximo envio.
 *
 * Regra do Odoo: somente um feedback ligado a um crm.lead carrega o ID do lead e
 * entra na fila de criacao de atividade; check-in e check-out nunca entram.
 * Os nomes dos campos seguem o contrato usado ate aqui e serao revistos quando o
 * contrato do fleet-routes-service for definido.
 */
fun buildVisitEventPayload(
    eventId: String,
    event: VisitEventDraft,
    sellerUid: String,
    sellerName: String,
    sellerEmail: String?,
    sellerState: String?,
    createdAtMillis: Long
): Map<String, Any?> = buildMap {
    val odooLeadId = event.customer.odooLeadId?.takeIf { it > 0L }
    val requiresOdooActivity = event.type == VisitEventType.FEEDBACK_SUBMITTED && odooLeadId != null

    put("id", eventId)
    put("routeId", event.routeId)
    put("stopId", event.stopId)
    put("customerId", event.customer.id)
    put("customerExternalId", event.customer.externalId)
    put("customerName", event.customer.opportunity?.takeIf { it.isNotBlank() } ?: event.customer.name)
    put("opportunity", event.customer.opportunity)
    put("clientName", event.customer.clientName)
    put("customerCnpjCpf", event.customer.cnpjCpf)
    put("sellerUid", sellerUid)
    put("sellerName", sellerName)
    put("sellerEmail", sellerEmail)
    put("state", sellerState)
    put("eventType", event.type.wireValue)
    put("attendanceId", event.attendanceId)
    put("visitStatus", event.visitStatus)
    put("feedback", event.feedback)
    put("notVisitedReason", event.notVisitedReason)
    put("commercialOutcome", event.commercialOutcome)
    put("nextAction", event.nextAction)
    put("nextActionDueDate", event.nextActionDueDate)
    put(
        "location",
        mapOf(
            "latitude" to event.location.latitude,
            "longitude" to event.location.longitude,
            "accuracyMeters" to event.locationAccuracyMeters
        )
    )
    put("distanceToCustomerMeters", event.distanceToCustomerMeters)
    put("plannedDistanceMeters", event.plannedDistanceMeters)
    put("plannedDurationSeconds", event.plannedDurationSeconds)
    put("actualDistanceMeters", event.actualDistanceMeters)
    put("actualDurationSeconds", event.actualDurationSeconds)
    put("movingDurationSeconds", event.movingDurationSeconds)
    put("stoppedDurationSeconds", event.stoppedDurationSeconds)
    put("visitDurationSeconds", event.visitDurationSeconds)
    put("locationSampleCount", event.locationSampleCount)
    put("locationSource", event.locationSource)
    put("createdAt", createdAtMillis)
    put("odooSyncStatus", if (requiresOdooActivity) "pending" else "not_required")
    put("odooRetryCount", 0)

    if (requiresOdooActivity) {
        put("odooLeadId", odooLeadId)
        put("odooOperation", "create_activity")
    }
}
