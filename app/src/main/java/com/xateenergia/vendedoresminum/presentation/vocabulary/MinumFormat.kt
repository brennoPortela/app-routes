package com.xateenergia.vendedoresminum.presentation.vocabulary

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formatos de exibicao compartilhados com o backoffice: datas DD/MM/AAAA e numeros
 * no padrao brasileiro (virgula decimal, ponto de milhar), independentes do idioma do aparelho.
 */
object MinumFormat {
    val PtBr: Locale = Locale("pt", "BR")

    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", PtBr)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", PtBr)

    /** Converte data ISO (AAAA-MM-DD) para DD/MM/AAAA; devolve o texto original se nao for ISO. */
    fun date(isoDate: String): String = runCatching {
        LocalDate.parse(isoDate.take(10)).format(dateFormatter)
    }.getOrDefault(isoDate)

    fun dateTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).format(dateTimeFormatter)

    fun integer(value: Number): String = NumberFormat.getIntegerInstance(PtBr).format(value)

    /** "1 parada", "3 paradas". */
    fun count(value: Int, singular: String, plural: String): String =
        "${integer(value)} ${if (value == 1) singular else plural}"

    fun decimal(value: Double, fractionDigits: Int = 1): String =
        NumberFormat.getNumberInstance(PtBr).apply {
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
        }.format(value)

    /** "850 m" abaixo de 1 km; "1,5 km" a partir dele. */
    fun distance(meters: Double): String =
        if (meters >= 1_000) "${decimal(meters / 1_000)} km" else "${integer(meters.toInt())} m"

    /** "45 min", "1h 05 min"; nunca menos de 1 minuto. */
    fun duration(seconds: Double): String {
        val totalMinutes = (seconds / 60).toInt().coerceAtLeast(1)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "${hours}h ${minutes.toString().padStart(2, '0')} min" else "$totalMinutes min"
    }

    fun percent(value: Int): String = "$value%"
}
