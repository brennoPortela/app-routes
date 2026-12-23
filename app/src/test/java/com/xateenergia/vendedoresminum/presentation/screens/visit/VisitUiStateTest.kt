package com.xateenergia.vendedoresminum.presentation.screens.visit

import com.xateenergia.vendedoresminum.domain.model.VisitAttendanceStatus
import com.xateenergia.vendedoresminum.presentation.screenshots.ScreenshotFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitUiStateTest {

    @Test
    fun `parada atual sem desfecho pede motivo para pular`() {
        val state = VisitUiState(navigationTargetCustomerId = 7L)
        assertFalse(state.currentTargetHasOutcome())
    }

    @Test
    fun `parada visitada ou ausente segue para a proxima sem motivo`() {
        assertTrue(VisitUiState(navigationTargetCustomerId = 7L, stopVisitStatuses = mapOf(7L to "visited")).currentTargetHasOutcome())
        assertTrue(VisitUiState(navigationTargetCustomerId = 7L, stopVisitStatuses = mapOf(7L to "not_visited")).currentTargetHasOutcome())
    }

    @Test
    fun `sem destino nao ha o que pular`() {
        assertTrue(VisitUiState().currentTargetHasOutcome())
    }

    @Test
    fun `check-in aberto continua alcancavel mesmo com outra parada como destino`() {
        val state = VisitUiState(
            optimizedStops = ScreenshotFixtures.optimized,
            navigationTargetCustomerId = ScreenshotFixtures.optimized[1].customer.id,
            activeAttendance = ScreenshotFixtures.attendance(VisitAttendanceStatus.IN_PROGRESS, checkInMinutesAgo = 5)
        )
        assertEquals(state.activeAttendance?.customerId, state.openAttendanceCustomer()?.id)
    }

    @Test
    fun `atendimento encerrado nao aparece como aberto`() {
        val state = VisitUiState(
            optimizedStops = ScreenshotFixtures.optimized,
            activeAttendance = ScreenshotFixtures.attendance(VisitAttendanceStatus.VISITED, checkInMinutesAgo = 5)
        )
        assertNull(state.openAttendanceCustomer())
    }
}
