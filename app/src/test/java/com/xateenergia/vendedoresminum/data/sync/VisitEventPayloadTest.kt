package com.xateenergia.vendedoresminum.data.sync

import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.VisitEventDraft
import com.xateenergia.vendedoresminum.domain.model.VisitEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VisitEventPayloadTest {

    @Test
    fun linkedFeedbackIsTheOnlyPayloadQueuedForOdoo() {
        val payload = payload(VisitEventType.FEEDBACK_SUBMITTED, odooLeadId = 58_680L)

        assertEquals("pending", payload["odooSyncStatus"])
        assertEquals("create_activity", payload["odooOperation"])
        assertEquals(58_680L, payload["odooLeadId"])
    }

    @Test
    fun unlinkedFeedbackIsRecordedWithoutEnteringTheOdooQueue() {
        val payload = payload(VisitEventType.FEEDBACK_SUBMITTED, odooLeadId = null)

        assertEquals("not_required", payload["odooSyncStatus"])
        assertFalse(payload.containsKey("odooOperation"))
        assertFalse(payload.containsKey("odooLeadId"))
    }

    @Test
    fun checkInNeverCarriesOdooFieldsEvenForLinkedCustomer() {
        val payload = payload(VisitEventType.CHECK_IN, odooLeadId = 58_680L)

        assertEquals("not_required", payload["odooSyncStatus"])
        assertFalse(payload.containsKey("odooOperation"))
        assertFalse(payload.containsKey("odooLeadId"))
    }

    @Test
    fun checkOutNeverCarriesOdooFieldsEvenForLinkedCustomer() {
        val payload = payload(VisitEventType.CHECK_OUT, odooLeadId = 58_680L)

        assertEquals("not_required", payload["odooSyncStatus"])
        assertFalse(payload.containsKey("odooOperation"))
        assertFalse(payload.containsKey("odooLeadId"))
    }

    private fun payload(type: VisitEventType, odooLeadId: Long?): Map<String, Any?> {
        val event = VisitEventDraft(
            routeId = "route-1",
            stopId = "stop-1",
            customer = Customer(
                id = 42L,
                name = "Contato",
                opportunity = "Empresa Minum",
                externalId = "MINUM-42",
                odooLeadId = odooLeadId,
                latitude = -20.4697,
                longitude = -54.6201
            ),
            type = type,
            feedback = "Visita concluida",
            location = Coordinate(-20.4697, -54.6201)
        )

        return buildVisitEventPayload(
            eventId = "event-1",
            event = event,
            sellerUid = "seller-1",
            sellerName = "Vendedor",
            sellerEmail = "vendedor@minum.com.br",
            sellerState = "MS",
            createdAtMillis = 1_765_000_000_000L
        )
    }
}
