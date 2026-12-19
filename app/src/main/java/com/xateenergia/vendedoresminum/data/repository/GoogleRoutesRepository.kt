package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.RoadRoute
import com.xateenergia.vendedoresminum.domain.model.RouteInstruction
import com.xateenergia.vendedoresminum.domain.repository.DirectionsRepository
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Calcula a rota pela Routes API do Google (computeRoutes) no plano Essentials:
 * sem trânsito em tempo real e com até 10 paradas intermediárias por chamada.
 * Rotas maiores viram várias chamadas, uma por trecho, juntadas numa rota só.
 * Não usa biblioteca nova: é uma chamada HTTP, como já era no cálculo anterior.
 */
@Singleton
class GoogleRoutesRepository @Inject constructor(
    private val credentials: RoutesCredentialsProvider
) : DirectionsRepository {
    override val providerName: String = "Google"
    override val maxCoordinates: Int = RoutesApiCodec.MAX_COORDINATES

    override suspend fun isConfigured(): Boolean = credentials.googleApiKey().isNotBlank()

    override suspend fun getDrivingRoute(points: List<Coordinate>): RoadRoute = withContext(Dispatchers.IO) {
        val chunks = RoutesApiCodec.splitIntoEssentialsRequests(points)
        val apiKey = credentials.googleApiKey()
        require(apiKey.isNotBlank()) { "Chave do Google não configurada no app." }
        val parts = coroutineScope {
            chunks.map { chunk -> async { requestRoute(chunk, apiKey) } }.awaitAll()
        }
        mergeRoutes(parts)
    }

    private fun requestRoute(points: List<Coordinate>, apiKey: String): RoadRoute {
        val body = RoutesApiCodec.buildRequestBody(points)

        val connection = (URL(RoutesApiCodec.ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("X-Goog-Api-Key", apiKey)
            setRequestProperty("X-Goog-FieldMask", RoutesApiCodec.FIELD_MASK)
        }

        return try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val responseCode = connection.responseCode
            val response = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            }
            if (responseCode !in 200..299) {
                error("Falha ao calcular rota no Google: ${response.errorMessage() ?: "HTTP $responseCode"}")
            }
            response.toRoadRoute()
        } finally {
            connection.disconnect()
        }
    }

    /** Junta os trechos: o primeiro ponto de cada trecho repete o último do anterior. */
    private fun mergeRoutes(parts: List<RoadRoute>): RoadRoute {
        if (parts.size == 1) return parts.single()
        return RoadRoute(
            points = parts.flatMapIndexed { index, part -> if (index == 0) part.points else part.points.drop(1) },
            distanceMeters = parts.sumOf { it.distanceMeters },
            durationSeconds = parts.sumOf { it.durationSeconds },
            instructions = parts.flatMap { it.instructions }
        )
    }

    private fun String.errorMessage(): String? {
        if (isBlank()) return null
        return runCatching { JSONObject(this).getJSONObject("error").optString("message") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: this
    }

    private fun String.toRoadRoute(): RoadRoute {
        val routes = JSONObject(this).optJSONArray("routes")
        require(routes != null && routes.length() > 0) { "O Google não encontrou uma rota para esses pontos." }
        val route = routes.getJSONObject(0)
        val encoded = route.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
        return RoadRoute(
            points = RoutesApiCodec.decodePolyline(encoded),
            distanceMeters = route.optDouble("distanceMeters", 0.0),
            durationSeconds = RoutesApiCodec.parseDurationSeconds(route.optString("duration")),
            instructions = route.toInstructions()
        )
    }

    private fun JSONObject.toInstructions(): List<RouteInstruction> {
        val legs = optJSONArray("legs") ?: return emptyList()
        return buildList {
            for (legIndex in 0 until legs.length()) {
                val steps = legs.getJSONObject(legIndex).optJSONArray("steps") ?: continue
                for (stepIndex in 0 until steps.length()) {
                    val step = steps.getJSONObject(stepIndex)
                    val text = step.optJSONObject("navigationInstruction")?.optString("instructions").orEmpty()
                    if (text.isBlank()) continue
                    val latLng = step.optJSONObject("startLocation")?.optJSONObject("latLng")
                    add(
                        RouteInstruction(
                            text = text,
                            distanceMeters = step.optDouble("distanceMeters", 0.0),
                            durationSeconds = RoutesApiCodec.parseDurationSeconds(step.optString("staticDuration")),
                            // Sem latitude ou longitude o optDouble devolve NaN, que
                            // quebra a camera do mapa: nesse caso fica sem ponto.
                            maneuverLocation = latLng
                                ?.takeIf { it.has("latitude") && it.has("longitude") }
                                ?.let { Coordinate(latitude = it.getDouble("latitude"), longitude = it.getDouble("longitude")) }
                        )
                    )
                }
            }
        }
    }
}
