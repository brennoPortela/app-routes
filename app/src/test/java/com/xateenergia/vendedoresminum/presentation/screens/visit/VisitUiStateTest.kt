package com.xateenergia.vendedoresminum.presentation.screens.visit

import org.junit.Assert.assertFalse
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
}
