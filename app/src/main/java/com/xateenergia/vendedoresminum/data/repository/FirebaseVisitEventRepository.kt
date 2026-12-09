package com.xateenergia.vendedoresminum.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.xateenergia.vendedoresminum.domain.model.VisitEventDraft
import com.xateenergia.vendedoresminum.domain.model.VisitEventType
import com.xateenergia.vendedoresminum.utils.StateUtils
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Registra eventos append-only para que o historico de uma visita nunca seja
 * substituido pelo proximo feedback. O node tambem ja carrega os metadados que
 * uma futura Cloud Function usara para criar atividades no Odoo com seguranca.
 */
@Singleton
class FirebaseVisitEventRepository @Inject constructor(
    private val firebaseDatabase: FirebaseDatabase,
    private val firebaseAuth: FirebaseAuth
) {
    suspend fun recordEvent(event: VisitEventDraft): Unit = withContext(Dispatchers.IO) {
        firebaseDatabase.reference.updateChildren(eventUpdates(listOf(event))).await()
    }

    suspend fun eventUpdates(events: List<VisitEventDraft>): Map<String, Any?> = withContext(Dispatchers.IO) {
        val currentUser = firebaseAuth.currentUser
            ?: error("Faca login novamente para registrar a visita.")
        val userSnapshot = firebaseDatabase.getReference("users").child(currentUser.uid).get().await()
        val sellerName = userSnapshot.child("name").getValue(String::class.java)
            ?: userSnapshot.child("displayName").getValue(String::class.java)
            ?: userSnapshot.child("email").getValue(String::class.java)
            ?: currentUser.email
            ?: currentUser.uid
        val sellerState = StateUtils.normalizeUf(userSnapshot.child("state").getValue(String::class.java))

        buildMap {
            events.forEach { event ->
                val eventId = firebaseDatabase.getReference("visitEvents")
                    .child(event.routeId)
                    .child(event.stopId)
                    .push()
                    .key
                    ?: error("Nao foi possivel gerar o evento da visita.")

                put(
                    "visitEvents/${event.routeId}/${event.stopId}/$eventId",
                    buildVisitEventPayload(
                        eventId = eventId,
                        event = event,
                        sellerUid = currentUser.uid,
                        sellerName = sellerName,
                        sellerEmail = currentUser.email,
                        sellerState = sellerState
                    )
                )
            }
        }
    }
}

/**
 * Mantem o contrato Android x Realtime Database testavel sem Firebase.
 * Somente um feedback ligado a um crm.lead pode carregar o ID e entrar na fila Odoo.
 */
internal fun buildVisitEventPayload(
    eventId: String,
    event: VisitEventDraft,
    sellerUid: String,
    sellerName: String,
    sellerEmail: String?,
    sellerState: String?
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
    put("eventType", event.type.firebaseValue)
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
    put("createdAt", ServerValue.TIMESTAMP)
    put("odooSyncStatus", if (requiresOdooActivity) "pending" else "not_required")
    put("odooRetryCount", 0)

    if (requiresOdooActivity) {
        put("odooLeadId", odooLeadId)
        put("odooOperation", "create_activity")
    }
}
