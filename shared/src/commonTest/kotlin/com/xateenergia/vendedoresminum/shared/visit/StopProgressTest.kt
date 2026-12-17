package com.xateenergia.vendedoresminum.shared.visit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class StopProgressTest {
    private val validFeedback = "Cliente pediu proposta para a filial"

    private fun StopProgress.then(event: StopEvent): StopProgress =
        assertIs<StopTransition.Changed>(apply(event)).progress

    @Test
    fun fullVisitRecordsTheStayTime() {
        val visited = StopProgress()
            .then(StopEvent.StartNavigation)
            .then(StopEvent.Arrive)
            .then(StopEvent.CheckIn(atMillis = 1_000_000L))
            .then(StopEvent.CheckOut(validFeedback, atMillis = 1_000_000L + 22 * 60_000L))

        assertEquals(StopPhase.VISITED, visited.phase)
        assertEquals(22 * 60L, visited.stayDurationSeconds)
        assertEquals(validFeedback, visited.feedback)
    }

    @Test
    fun repeatedTapsDoNotRestartNavigationNorTheTimer() {
        val navigating = StopProgress().then(StopEvent.StartNavigation)
        assertEquals(StopTransition.Unchanged, navigating.apply(StopEvent.StartNavigation))

        val checkedIn = navigating.then(StopEvent.CheckIn(atMillis = 5_000L))
        assertEquals(StopTransition.Unchanged, checkedIn.apply(StopEvent.CheckIn(atMillis = 9_000L)))
        assertEquals(5_000L, checkedIn.checkInAtMillis)
    }

    @Test
    fun checkOutNeedsCheckInAndAValidFeedback() {
        assertIs<StopTransition.Rejected>(StopProgress().apply(StopEvent.CheckOut(validFeedback, 1L)))

        val checkedIn = StopProgress().then(StopEvent.CheckIn(atMillis = 1L))
        val rejected = assertIs<StopTransition.Rejected>(checkedIn.apply(StopEvent.CheckOut("ok", 2L)))
        assertEquals("Faltam 13 caracteres", rejected.message)
    }

    @Test
    fun absenceNeedsAReasonNoteOnlyForOtherAndHasNoTimer() {
        val checkedIn = StopProgress().then(StopEvent.CheckIn(atMillis = 1L))
        val otherWithoutNote = checkedIn.apply(StopEvent.MarkAbsent(StopReason.OTHER, "  ", 2L))
        assertEquals("Explique o motivo em poucas palavras", assertIs<StopTransition.Rejected>(otherWithoutNote).message)

        val absent = checkedIn.then(StopEvent.MarkAbsent(StopReason.PLACE_CLOSED, null, 2L))
        assertEquals(StopPhase.ABSENT, absent.phase)
        assertEquals(StopReason.PLACE_CLOSED, absent.reason)
        assertNull(absent.stayDurationSeconds)
    }

    @Test
    fun skipNeedsAReasonCanBeUndoneAndIsBlockedDuringCheckIn() {
        val skipped = StopProgress().then(StopEvent.Skip(StopReason.CLIENT_ABSENT, null))
        assertEquals(StopPhase.SKIPPED, skipped.phase)
        assertEquals(StopPhase.PENDING, skipped.then(StopEvent.UndoSkip).phase)

        val checkedIn = StopProgress().then(StopEvent.CheckIn(atMillis = 1L))
        assertIs<StopTransition.Rejected>(checkedIn.apply(StopEvent.Skip(StopReason.CLIENT_ABSENT, null)))
    }

    @Test
    fun closedStopsDoNotChangeAnymore() {
        val absent = StopProgress().then(StopEvent.MarkAbsent(StopReason.CLIENT_REFUSED, null, 1L))
        assertIs<StopTransition.Rejected>(absent.apply(StopEvent.CheckIn(atMillis = 2L)))
        assertIs<StopTransition.Rejected>(absent.apply(StopEvent.Skip(StopReason.OTHER, "x")))
    }

    @Test
    fun routeCanOnlyBePausedOutsideACheckIn() {
        val pending = StopProgress()
        val checkedIn = StopProgress().then(StopEvent.CheckIn(atMillis = 1L))
        assertNull(RoutePause.problem(listOf(pending)))
        assertEquals(
            "Faça o check-out ou registre a ausência antes de pausar a rota",
            RoutePause.problem(listOf(pending, checkedIn))
        )
    }

    @Test
    fun stayTimerNeverGoesNegative() {
        assertEquals(90L, StayTimer.elapsedSeconds(checkInAtMillis = 0L, nowMillis = 90_999L))
        assertEquals(0L, StayTimer.elapsedSeconds(checkInAtMillis = 10_000L, nowMillis = 5_000L))
    }

    @Test
    fun reasonsRoundTripTheirStoredValue() {
        StopReason.entries.forEach { assertEquals(it, StopReason.fromWire(it.wireValue)) }
        assertNull(StopReason.fromWire("motivo_antigo"))
    }
}
