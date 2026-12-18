package com.xateenergia.vendedoresminum.presentation.screens.visit

/** Foto da visita guardada no aparelho (ate 3 por parada). */
data class AttendancePhoto(val id: String, val filePath: String)

/** O que a ficha entrega no check-out: o feedback e os detalhes opcionais. */
data class VisitCompletion(
    val feedback: String,
    val commercialOutcome: String? = null,
    val nextAction: String = "",
    val nextActionDueDate: String = ""
)
