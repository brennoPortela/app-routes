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

    /** Só os campos que o app usa: o Google cobra e responde de acordo com a máscara. */
    const val FIELD_MASK = "routes.distanceMeters," +
        "routes.duration," +
        "routes.polyline.encodedPolyline," +
        "routes.legs.steps.distanceMeters," +
        "routes.legs.steps.staticDuration," +
        "routes.legs.steps.startLocation," +
        "routes.legs.steps.navigationInstruction"

    fun buildRequestBody(points: List<Coordinate>): String {
        require(points.size >= 2) { "Selecione pelo menos dois pontos para calcular a rota." }
        require(points.size <= MAX_COORDINATES) {
            "O Google calcula até $MAX_COORDINATES pontos por rota. Reduza a seleção."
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
            append("\"routingPreference\":\"TRAFFIC_AWARE\",")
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
