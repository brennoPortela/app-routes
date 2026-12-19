package com.xateenergia.vendedoresminum.shared.visit

/** Etapa de uma parada no ciclo de campo. */
enum class StopPhase(val wireValue: String) {
    PENDING("pending"),
    NAVIGATING("navigating"),
    ARRIVED("arrived"),
    CHECKED_IN("checked_in"),
    VISITED("visited"),
    ABSENT("absent"),
    SKIPPED("skipped");

    /**
     * Visitada ou ausente: a tentativa esta encerrada e o resultado ja esta na fila.
     * Visitada nao muda mais; ausente pode receber uma nova tentativa (ver [StopEvent.CheckIn]).
     */
    val isFinal: Boolean get() = this == VISITED || this == ABSENT
}

/**
 * Situacao de uma parada. Todas as mudancas passam por [apply], para que a tela,
 * o banco e a fila de envio sigam a mesma regra.
 */
data class StopProgress(
    val phase: StopPhase = StopPhase.PENDING,
    val checkInAtMillis: Long? = null,
    val checkOutAtMillis: Long? = null,
    val feedback: String? = null,
    val reason: StopReason? = null,
    val reasonNote: String? = null,
    val closedAtMillis: Long? = null,
    /**
     * Tentativa atual, a partir de 1. Voltar a um cliente ausente abre a tentativa
     * seguinte; cada tentativa encerrada gera o seu proprio registro na fila.
     */
    val attempt: Int = 1
) {
    /** Tempo de permanencia, so para visitas com check-in e check-out. */
    val stayDurationSeconds: Long?
        get() {
            val start = checkInAtMillis ?: return null
            val end = checkOutAtMillis ?: return null
            return StayTimer.elapsedSeconds(start, end)
        }

    fun apply(event: StopEvent): StopTransition = when (event) {
        StopEvent.StartNavigation -> when (phase) {
            StopPhase.PENDING -> StopTransition.Changed(copy(phase = StopPhase.NAVIGATING))
            // Segundo toque, rotacao ou volta do background: nada muda, nada e cobrado de novo.
            StopPhase.NAVIGATING -> StopTransition.Unchanged
            else -> StopTransition.Rejected("Esta parada não está aguardando navegação")
        }

        StopEvent.Arrive -> when (phase) {
            StopPhase.PENDING, StopPhase.NAVIGATING -> StopTransition.Changed(copy(phase = StopPhase.ARRIVED))
            StopPhase.ARRIVED -> StopTransition.Unchanged
            else -> StopTransition.Rejected("Esta parada não está a caminho")
        }

        is StopEvent.CheckIn -> when (phase) {
            StopPhase.PENDING, StopPhase.NAVIGATING, StopPhase.ARRIVED ->
                StopTransition.Changed(copy(phase = StopPhase.CHECKED_IN, checkInAtMillis = event.atMillis))
            // Duplo toque no check-in nao zera o cronometro.
            StopPhase.CHECKED_IN -> StopTransition.Unchanged
            // Retorno ao cliente ausente: nova tentativa, do zero. A ausencia anterior
            // continua na fila com a chave dela.
            StopPhase.ABSENT -> StopTransition.Changed(
                StopProgress(
                    phase = StopPhase.CHECKED_IN,
                    checkInAtMillis = event.atMillis,
                    attempt = attempt + 1
                )
            )
            else -> StopTransition.Rejected("Esta parada já foi encerrada")
        }

        is StopEvent.CheckOut -> when {
            phase == StopPhase.VISITED -> StopTransition.Unchanged
            phase != StopPhase.CHECKED_IN -> StopTransition.Rejected("Faça o check-in antes do check-out")
            else -> VisitFeedbackRules.check(event.feedback).problem
                ?.let { StopTransition.Rejected(it) }
                ?: StopTransition.Changed(
                    copy(
                        phase = StopPhase.VISITED,
                        checkOutAtMillis = event.atMillis,
                        feedback = event.feedback.trim(),
                        closedAtMillis = event.atMillis
                    )
                )
        }

        is StopEvent.MarkAbsent -> when {
            phase.isFinal -> StopTransition.Rejected("Esta parada já foi encerrada")
            phase == StopPhase.SKIPPED -> StopTransition.Rejected("Retome a parada antes de registrar a ausência")
            else -> event.reason.problemWith(event.note)
                ?.let { StopTransition.Rejected(it) }
                ?: StopTransition.Changed(
                    // Ausencia nao tem cronometro: o check-in, se houve, nao vira permanencia.
                    copy(
                        phase = StopPhase.ABSENT,
                        checkOutAtMillis = null,
                        reason = event.reason,
                        reasonNote = event.note?.trim()?.takeIf { it.isNotEmpty() },
                        closedAtMillis = event.atMillis
                    )
                )
        }

        is StopEvent.Skip -> when (phase) {
            StopPhase.PENDING, StopPhase.NAVIGATING, StopPhase.ARRIVED ->
                event.reason.problemWith(event.note)
                    ?.let { StopTransition.Rejected(it) }
                    ?: StopTransition.Changed(
                        copy(
                            phase = StopPhase.SKIPPED,
                            reason = event.reason,
                            reasonNote = event.note?.trim()?.takeIf { it.isNotEmpty() }
                        )
                    )
            StopPhase.CHECKED_IN -> StopTransition.Rejected("Faça o check-out ou registre a ausência antes de pular")
            StopPhase.SKIPPED -> StopTransition.Unchanged
            else -> StopTransition.Rejected("Esta parada já foi encerrada")
        }

        StopEvent.UndoSkip -> when (phase) {
            StopPhase.SKIPPED -> StopTransition.Changed(copy(phase = StopPhase.PENDING, reason = null, reasonNote = null))
            else -> StopTransition.Unchanged
        }
    }
}

sealed interface StopEvent {
    data object StartNavigation : StopEvent
    data object Arrive : StopEvent
    data class CheckIn(val atMillis: Long) : StopEvent
    data class CheckOut(val feedback: String, val atMillis: Long) : StopEvent
    data class MarkAbsent(val reason: StopReason, val note: String?, val atMillis: Long) : StopEvent
    data class Skip(val reason: StopReason, val note: String?) : StopEvent
    data object UndoSkip : StopEvent
}

sealed interface StopTransition {
    data class Changed(val progress: StopProgress) : StopTransition
    /** O evento ja estava aplicado (toque repetido): nada a gravar. */
    data object Unchanged : StopTransition
    data class Rejected(val message: String) : StopTransition
}

/** Pausar a rota: so fora do check-in, para o cronometro de permanencia seguir correndo. */
object RoutePause {
    fun problem(stops: Collection<StopProgress>): String? =
        if (stops.any { it.phase == StopPhase.CHECKED_IN }) {
            "Faça o check-out ou registre a ausência antes de pausar a rota"
        } else {
            null
        }
}

/** Cronometro de permanencia, calculado sempre a partir do horario do check-in gravado. */
object StayTimer {
    /** Segundos desde o check-in; nunca negativo, mesmo se o relogio do aparelho voltar. */
    fun elapsedSeconds(checkInAtMillis: Long, nowMillis: Long): Long =
        ((nowMillis - checkInAtMillis) / 1_000L).coerceAtLeast(0L)
}
