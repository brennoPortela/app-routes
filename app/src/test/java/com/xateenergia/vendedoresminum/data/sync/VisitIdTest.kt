package com.xateenergia.vendedoresminum.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class VisitIdTest {
    @Test
    fun mesma_visita_no_mesmo_aparelho_mantem_o_id() {
        assertEquals(visitIdFor("aparelho-1", "visit:r:p"), visitIdFor("aparelho-1", "visit:r:p"))
    }

    @Test
    fun outro_aparelho_ou_outra_tentativa_tem_outro_id() {
        val first = visitIdFor("aparelho-1", "visit:r:p")
        assertNotEquals(first, visitIdFor("aparelho-2", "visit:r:p"))
        assertNotEquals(first, visitIdFor("aparelho-1", "visit:r:p:2"))
    }

    @Test
    fun formato_aceito_pelo_backend() {
        assertEquals(true, Regex("^[A-Za-z0-9-]{8,64}$").matches(visitIdFor("a", "b")))
    }
}
