package com.xateenergia.vendedoresminum.data.entities

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerOdooIdentifiersTest {

    @Test
    fun preservesMinumAndOdooIdentifiersFromEntityToDomain() {
        val customer = CustomerEntity(
            id = 1L,
            name = "Oportunidade controlada",
            latitude = -20.4697,
            longitude = -54.6201,
            externalId = "CL53242",
            minumCode = "CL53242",
            odooLeadId = 58_680L,
            odooExternalId = "__export__.crm_lead_58680_43866912"
        )

        val domain = customer.toDomain()

        assertEquals("CL53242", domain.externalId)
        assertEquals("CL53242", domain.minumCode)
        assertEquals(58_680L, domain.odooLeadId)
        assertEquals("__export__.crm_lead_58680_43866912", domain.odooExternalId)
    }
}
