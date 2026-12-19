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
    fun visitedStopsDoNotChangeAnymore() {
        val visited = StopProgress()
            .then(StopEvent.CheckIn(atMillis = 1L))
            .then(StopEvent.CheckOut(validFeedback, 2L))
        assertIs<StopTransition.Rejected>(visited.apply(StopEvent.CheckIn(atMillis = 3L)))
        assertIs<StopTransition.Rejected>(visited.apply(StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, null, 3L)))
        assertIs<StopTransition.Rejected>(visited.apply(StopEvent.Skip(StopReason.OTHER, "x")))
    }

    @Test
    fun absentStopAcceptsANewCheckInAsTheNextAttempt() {
        val absent = StopProgress()
            .then(StopEvent.CheckIn(atMillis = 1L))
            .then(StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, null, 2L))
        assertEquals(1, absent.attempt)
        assertIs<StopTransition.Rejected>(absent.apply(StopEvent.Skip(StopReason.OTHER, "x")))
        assertIs<StopTransition.Rejected>(absent.apply(StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, null, 3L)))

        val back = absent.then(StopEvent.CheckIn(atMillis = 10_000L))
        assertEquals(StopPhase.CHECKED_IN, back.phase)
        assertEquals(2, back.attempt)
        assertEquals(10_000L, back.checkInAtMillis)
        // Nova tentativa comeca limpa: nada da ausencia anterior.
        assertNull(back.reason)
        assertNull(back.closedAtMillis)
        // Duplo toque no check-in do retorno nao abre uma terceira tentativa.
        assertEquals(StopTransition.Unchanged, back.apply(StopEvent.CheckIn(atMillis = 11_000L)))

        val visited = back.then(StopEvent.CheckOut(validFeedback, 10_000L + 5 * 60_000L))
        assertEquals(StopPhase.VISITED, visited.phase)
        assertEquals(2, visited.attempt)
        assertEquals(5 * 60L, visited.stayDurationSeconds)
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
