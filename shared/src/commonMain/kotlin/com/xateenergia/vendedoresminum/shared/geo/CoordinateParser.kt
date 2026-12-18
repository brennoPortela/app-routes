package com.xateenergia.vendedoresminum.shared.geo

/**
 * Le uma coordenada colada pelo vendedor ou pelo testador. Aceita:
 * - "-3.7319, -38.5267", "-3.7319 -38.5267" ou "-3,7319; -38,5267";
 * - links do Google Maps com "@lat,lng" ou "q=lat,lng".
 * Devolve null quando nao da para ter certeza do ponto.
 */
object CoordinateParser {
    private const val NUMBER = """-?\d{1,3}(?:[.,]\d+)?"""
    private val atPattern = Regex("""@($NUMBER),($NUMBER)""")
    private val queryPattern = Regex("""[?&](?:q|ll|query|destination)=($NUMBER)(?:,|%2C)($NUMBER)""")
    private val numberPattern = Regex(NUMBER)

    fun parse(text: String): Coordinate? {
        val input = text.trim()
        if (input.isEmpty()) return null

        val fromLink = (atPattern.find(input) ?: queryPattern.find(input))
            ?.let { match -> build(match.groupValues[1], match.groupValues[2]) }
        if (fromLink != null) return fromLink
        if (input.contains("://")) return null

        val numbers = numberPattern.findAll(input).map { it.value }.toList()
        if (numbers.size != 2) return null
        return build(numbers[0], numbers[1])
    }

    private fun build(latitudeText: String, longitudeText: String): Coordinate? {
        val latitude = latitudeText.replace(',', '.').toDoubleOrNull() ?: return null
        val longitude = longitudeText.replace(',', '.').toDoubleOrNull() ?: return null
        return Coordinate(latitude, longitude).takeIf { it.isPlausible() }
    }
}

/** Dentro do mapa e diferente de 0,0 (valor tipico de GPS ou cadastro vazio). */
fun Coordinate.isPlausible(): Boolean =
    latitude in -90.0..90.0 &&
        longitude in -180.0..180.0 &&
        !(latitude == 0.0 && longitude == 0.0)
