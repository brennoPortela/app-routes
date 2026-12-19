package com.xateenergia.vendedoresminum.utils

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val ptBr = Locale("pt", "BR")

    /** Ate 999 m em metros; dali em diante em km com uma casa. */
    fun distance(meters: Double): String {
        return if (meters < 1000.0) {
            "${meters.toInt()} m"
        } else {
            // NumberFormat nao e seguro entre threads: um por chamada.
            val format = NumberFormat.getNumberInstance(ptBr).apply {
                minimumFractionDigits = 1
                maximumFractionDigits = 1
            }
            "${format.format(meters / 1000.0)} km"
        }
    }

    // DateTimeFormatter pode ser compartilhado entre threads (SimpleDateFormat nao).
    private val dateTimeFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", ptBr)

    /** Usa o fuso atual do aparelho a cada chamada (o vendedor pode mudar de fuso). */
    fun dateTime(timestamp: Long): String =
        dateTimeFormat.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))
}
