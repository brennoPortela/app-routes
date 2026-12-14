package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.Coordinate

/**
 * Partes puras da integração com a Routes API do Google (computeRoutes):
 * montagem do corpo da requisição, leitura de durações e decodificação da
 * polyline. Ficam fora do repositório para serem testadas sem Android.
 */
object RoutesApiCodec {
    const val ENDPOINT = "https://routes.googleapis.com/directions/v2:computeRoutes"

    /** A Routes API aceita até 25 paradas intermediárias além da origem e do destino. */
    const val MAX_INTERMEDIATES = 25
    const val MAX_COORDINATES = MAX_INTERMEDIATES + 2

    /**
     * Acima de 10 paradas intermediárias o Google cobra a chamada como Pro.
     * Rotas maiores são divididas em trechos de até 10 paradas intermediárias,
     * para que todas as chamadas fiquem no plano Essentials.
     */
    const val ESSENTIALS_MAX_INTERMEDIATES = 10
    const val ESSENTIALS_MAX_POINTS = ESSENTIALS_MAX_INTERMEDIATES + 2

    /** Só os campos que o app usa: o Google cobra e responde de acordo com a máscara. */
    const val FIELD_MASK = "routes.distanceMeters," +
        "routes.duration," +
        "routes.polyline.encodedPolyline," +
        "routes.legs.steps.distanceMeters," +
        "routes.legs.steps.staticDuration," +
        "routes.legs.steps.startLocation," +
        "routes.legs.steps.navigationInstruction"

    /**
     * Divide a rota em trechos de até [ESSENTIALS_MAX_POINTS] pontos. Cada trecho
     * começa no último ponto do anterior, para a linha seguir sem cortes.
     * Exemplo: 25 pontos viram 3 trechos (pontos 1-12, 12-23 e 23-25).
     */
    fun splitIntoEssentialsRequests(points: List<Coordinate>): List<List<Coordinate>> {
        require(points.size >= 2) { "Selecione pelo menos dois pontos para calcular a rota." }
        require(points.size <= MAX_COORDINATES) {
            "O Google calcula até $MAX_COORDINATES pontos por rota. Reduza a seleção."
        }
        if (points.size <= ESSENTIALS_MAX_POINTS) return listOf(points)
        val chunks = mutableListOf<List<Coordinate>>()
        var start = 0
        while (start < points.lastIndex) {
            val end = minOf(start + ESSENTIALS_MAX_POINTS - 1, points.lastIndex)
            chunks += points.subList(start, end + 1)
            start = end
        }
        return chunks
    }

    /**
     * Corpo de uma chamada no plano Essentials: sem trânsito em tempo real
     * (TRAFFIC_UNAWARE) e com até [ESSENTIALS_MAX_INTERMEDIATES] paradas intermediárias.
     */
    fun buildRequestBody(points: List<Coordinate>): String {
        require(points.size >= 2) { "Selecione pelo menos dois pontos para calcular a rota." }
        require(points.size <= ESSENTIALS_MAX_POINTS) {
            "Cada chamada ao Google aceita até $ESSENTIALS_MAX_POINTS pontos no plano Essentials."
        }
        val origin = points.first()
        val destination = points.last()
        val intermediates = points.subList(1, points.size - 1)
        return buildString {
            append('{')
            append("\"origin\":").append(waypoint(origin)).append(',')
            append("\"destination\":").append(waypoint(destination)).append(',')
            if (intermediates.isNotEmpty()) {
                append("\"intermediates\":[")
                append(intermediates.joinToString(",") { waypoint(it) })
                append("],")
            }
            append("\"travelMode\":\"DRIVE\",")
            append("\"routingPreference\":\"TRAFFIC_UNAWARE\",")
            append("\"languageCode\":\"pt-BR\",")
            append("\"units\":\"METRIC\"")
            append('}')
        }
    }

    private fun waypoint(point: Coordinate): String {
        return "{\"location\":{\"latLng\":{\"latitude\":${point.latitude},\"longitude\":${point.longitude}}}}"
    }

    /** A Routes API devolve durações como texto em segundos, por exemplo "165s" ou "3.5s". */
    fun parseDurationSeconds(value: String?): Double {
        if (value.isNullOrBlank()) return 0.0
        return value.trim().removeSuffix("s").toDoubleOrNull() ?: 0.0
    }

    /** Decodifica o formato "Encoded Polyline" do Google (precisão de 5 casas). */
    fun decodePolyline(encoded: String): List<Coordinate> {
        val result = ArrayList<Coordinate>()
        var index = 0
        var latitude = 0
        var longitude = 0
        while (index < encoded.length) {
            val latChange = readValue(encoded, index).also { index = it.second }.first
            val lngChange = readValue(encoded, index).also { index = it.second }.first
            latitude += latChange
            longitude += lngChange
            result += Coordinate(latitude = latitude / 1e5, longitude = longitude / 1e5)
        }
        return result
    }

    private fun readValue(encoded: String, start: Int): Pair<Int, Int> {
        var index = start
        var shift = 0
        var accumulator = 0
        while (true) {
            require(index < encoded.length) { "Polyline incompleta na resposta do Google." }
            val chunk = encoded[index++].code - 63
            accumulator = accumulator or ((chunk and 0x1f) shl shift)
            shift += 5
            if (chunk < 0x20) break
        }
        val value = if (accumulator and 1 != 0) (accumulator shr 1).inv() else accumulator shr 1
        return value to index
    }
}
