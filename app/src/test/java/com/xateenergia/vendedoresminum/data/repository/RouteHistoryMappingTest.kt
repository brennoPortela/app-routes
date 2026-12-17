package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.PlannedRouteStopSummary
import com.xateenergia.vendedoresminum.domain.model.PlannedRouteSummary
import com.xateenergia.vendedoresminum.presentation.vocabulary.RouteVocabulary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** O historico agora sai das rotas guardadas no aparelho. */
class RouteHistoryMappingTest {

    @Test
    fun localRouteShowsCompletionFromTheDeviceInTheHistory() {
        val completed = route(isCompleted = true, reason = null).toHistory()
        val notCompleted = route(isCompleted = false, reason = "Cliente fechado").toHistory()
        val open = route(isCompleted = false, reason = null).toHistory()

        assertEquals("7", completed.id)
        assertEquals(RouteVocabulary.Completed, RouteVocabulary.routeStatus(completed.status, completed.isCompleted, completed.notCompletedReason))
        assertEquals(RouteVocabulary.NotCompleted, RouteVocabulary.routeStatus(notCompleted.status, notCompleted.isCompleted, notCompleted.notCompletedReason))
        assertEquals(RouteVocabulary.Planned, RouteVocabulary.routeStatus(open.status, open.isCompleted, open.notCompletedReason))
        // Distancia e duracao calculadas nao ficam no banco local: o historico mostra "nao informado".
        assertNull(completed.distanceMeters)
    }

    @Test
    fun localStopKeepsFeedbackAndContactInTheHistory() {
        val stop = PlannedRouteStopSummary(
            routeId = 7L,
            customerId = 42L,
            orderIndex = 2,
            distanceMeters = 850.0,
            visitStatus = "visited",
            feedback = "Cliente pediu proposta para a filial do centro",
            feedbackAt = 1_765_000_000_000L,
            feedbackLatitude = -3.73,
            feedbackLongitude = -38.52,
            customerName = "Padaria Pao Dourado",
            companyName = null,
            phone = null
        ).toHistory()

        assertEquals("7", stop.routeId)
        assertEquals("42", stop.customerId)
        assertEquals(2, stop.orderIndex)
        assertEquals("visited", stop.visitStatus)
        assertEquals("Cliente pediu proposta para a filial do centro", stop.feedback)
        assertNull(stop.companyName)
    }

    private fun route(isCompleted: Boolean, reason: String?) = PlannedRouteSummary(
        id = 7L,
        name = "Aldeota - manha",
        mainCustomerName = null,
        mainLatitude = -3.73,
        mainLongitude = -38.52,
        radiusKm = 5.0,
        createdAt = 1_765_000_000_000L,
        isCompleted = isCompleted,
        notCompletedReason = reason,
        stopCount = 4
    )
}
