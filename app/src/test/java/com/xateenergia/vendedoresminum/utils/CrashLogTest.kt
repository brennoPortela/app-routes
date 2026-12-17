package com.xateenergia.vendedoresminum.utils

import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogTest {

    @Test
    fun reportNamesTheThreadTheErrorAndWhereItHappened() {
        val report = CrashLog.format("main", IllegalStateException("Parada sem coordenada"), 0L)

        assertTrue(report.startsWith("Travamento em "))
        assertTrue(report.contains("(thread main)"))
        assertTrue(report.contains("IllegalStateException: Parada sem coordenada"))
        assertTrue(report.contains("CrashLogTest"))
    }
}
