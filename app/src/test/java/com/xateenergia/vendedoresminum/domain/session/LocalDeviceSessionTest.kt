package com.xateenergia.vendedoresminum.domain.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LocalDeviceSessionTest {

    @Test
    fun keepsTheSameDeviceIdAcrossCallsAndRestarts() {
        val store = MemoryStore()
        var generated = 0
        val first = LocalDeviceSession(store) { "id-${++generated}" }.currentUser()
        val again = LocalDeviceSession(store) { "id-${++generated}" }.currentUser()

        assertEquals("id-1", first.uid)
        assertEquals("id-1", again.uid)
        assertEquals(1, generated)
    }

    @Test
    fun withoutLoginTheUserIsNotAuthenticatedAndHasAReadableName() {
        val user = LocalDeviceSession(MemoryStore()) { "id" }.currentUser()

        assertFalse(user.isAuthenticated)
        assertEquals("Vendedor", user.displayLabel)
        assertEquals("Ana", user.copy(displayName = "  Ana ").displayLabel)
    }

    private class MemoryStore : SessionStore {
        private val values = mutableMapOf<String, String>()
        override fun read(key: String): String? = values[key]
        override fun write(key: String, value: String) {
            values[key] = value
        }
    }
}
