package com.xateenergia.vendedoresminum.presentation.vocabulary

import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteVocabularyTest {

    @Test
    fun `status da rota usa os rotulos e tons do backoffice`() {
        assertEquals(StatusLabel("Planejada", MinumTone.Neutral), RouteVocabulary.routeStatus("planned"))
        assertEquals(StatusLabel("Atribuída", MinumTone.Info), RouteVocabulary.routeStatus("assigned"))
        assertEquals(StatusLabel("Em andamento", MinumTone.Mint), RouteVocabulary.routeStatus("in_progress"))
        assertEquals(StatusLabel("Concluída", MinumTone.Good), RouteVocabulary.routeStatus("completed"))
        assertEquals(StatusLabel("Não realizada", MinumTone.Bad), RouteVocabulary.routeStatus("not_completed"))
    }

    @Test
    fun `variantes antigas em portugues sao reconhecidas`() {
        assertEquals(RouteVocabulary.Completed, RouteVocabulary.routeStatus("Concluída"))
        assertEquals(RouteVocabulary.NotCompleted, RouteVocabulary.routeStatus("nao realizada"))
        assertEquals(RouteVocabulary.NotCompleted, RouteVocabulary.routeStatus("nao_concluida"))
        assertEquals(RouteVocabulary.InProgress, RouteVocabulary.routeStatus("em andamento"))
    }

    @Test
    fun `status vazio usa os campos de conclusao`() {
        assertEquals(RouteVocabulary.Planned, RouteVocabulary.routeStatus(null))
        assertEquals(RouteVocabulary.Completed, RouteVocabulary.routeStatus("", isCompleted = true))
        assertEquals(
            RouteVocabulary.NotCompleted,
            RouteVocabulary.routeStatus("planned", notCompletedReason = "Cliente ausente")
        )
    }

    @Test
    fun `atendimento da parada`() {
        assertEquals(StatusLabel("Visitado", MinumTone.Good), RouteVocabulary.stopStatus("visited"))
        assertEquals(StatusLabel("Não visitado", MinumTone.Bad), RouteVocabulary.stopStatus("not_visited"))
        assertEquals(RouteVocabulary.Pending, RouteVocabulary.stopStatus("assigned"))
        assertEquals(RouteVocabulary.Pending, RouteVocabulary.stopStatus(null))
    }

    @Test
    fun `faixas de proximidade seguem os limites do backoffice`() {
        assertEquals(RouteVocabulary.Near, RouteVocabulary.proximity(0.0))
        assertEquals(RouteVocabulary.Near, RouteVocabulary.proximity(150.0))
        assertEquals(RouteVocabulary.Nearby, RouteVocabulary.proximity(150.1))
        assertEquals(RouteVocabulary.Nearby, RouteVocabulary.proximity(500.0))
        assertEquals(RouteVocabulary.Distant, RouteVocabulary.proximity(500.1))
        assertEquals(RouteVocabulary.Distant, RouteVocabulary.proximity(1_500.0))
        assertEquals(RouteVocabulary.VeryDistant, RouteVocabulary.proximity(1_500.1))
        assertEquals(RouteVocabulary.Unavailable, RouteVocabulary.proximity(null))
        assertEquals(RouteVocabulary.Unavailable, RouteVocabulary.proximity(Double.NaN))
        assertEquals(MinumTone.Good, RouteVocabulary.Near.tone)
        assertEquals(MinumTone.Info, RouteVocabulary.Nearby.tone)
        assertEquals(MinumTone.Caution, RouteVocabulary.Distant.tone)
        assertEquals(MinumTone.Bad, RouteVocabulary.VeryDistant.tone)
    }

    @Test
    fun `contador de paradas usa o limite de 24`() {
        assertEquals("5/24", RouteVocabulary.stopCounter(5))
        assertFalse(RouteVocabulary.isOverStopLimit(24))
        assertTrue(RouteVocabulary.isOverStopLimit(25))
    }

    @Test
    fun `trava de auditoria segue a execucao registrada`() {
        assertFalse(RouteVocabulary.hasRecordedExecution("planned", stopStatuses = listOf("assigned", null)))
        assertFalse(RouteVocabulary.hasRecordedExecution("assigned"))
        assertTrue(RouteVocabulary.hasRecordedExecution("in_progress"))
        assertTrue(RouteVocabulary.hasRecordedExecution("assigned", stopStatuses = listOf("visited")))
        assertTrue(RouteVocabulary.hasRecordedExecution("planned", isCompleted = true))
        assertTrue(RouteVocabulary.hasRecordedExecution("planned", notCompletedReason = "Chuva"))
    }
}
