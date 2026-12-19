package com.xateenergia.vendedoresminum.shared.navigation

import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import com.xateenergia.vendedoresminum.shared.geo.GeoDistance
import kotlin.math.roundToLong

/** Como o vendedor e guiado ate a parada. */
enum class NavigationMode {
    /** Dentro do app, pelo Navigation SDK (padrao, precisa da chave do Google). */
    IN_APP,

    /** Abre o app Google Maps para cada parada (NAV_MODE=maps, nao precisa de chave). */
    MAPS_APP,

    /** Sem chave: o app segue funcionando com a ordem da rota e distancia em linha reta. */
    NO_KEY;

    companion object {
        const val NO_KEY_MESSAGE = "Navegação indisponível: chave do Google não configurada"

        /** [configuredMode] e o NAV_MODE ("app" por padrao); [apiKey] pode estar vazia. */
        fun resolve(configuredMode: String, apiKey: String): NavigationMode = when {
            configuredMode.trim().equals("maps", ignoreCase = true) -> MAPS_APP
            apiKey.isBlank() -> NO_KEY
            else -> IN_APP
        }
    }
}

/**
 * Protege a cota do Navigation SDK, que cobra por destino enviado: o mesmo
 * destino so e enviado uma vez, mesmo com a tela girando, o app voltando do
 * fundo ou um toque duplo em "Iniciar". Vive enquanto o app estiver aberto.
 */
class DestinationGuard {
    private var current: String? = null

    /** true quando o destino e novo e deve ser enviado ao Google. */
    fun claim(destinationKey: String): Boolean {
        if (current == destinationKey) return false
        current = destinationKey
        return true
    }

    /** Esquece o destino (navegacao encerrada ou falhou), para poder enviar de novo. */
    fun release() {
        current = null
    }

    val activeDestination: String? get() = current

    companion object {
        /** Chave do destino: a parada e o ponto. A posicao do vendedor nao entra. */
        fun keyFor(stopId: String, target: Coordinate): String =
            "$stopId@${target.latitude},${target.longitude}"
    }
}

/** Distancia sem a Routes API, sempre dita como "em linha reta" para nao enganar. */
object StraightLine {
    fun meters(from: Coordinate, to: Coordinate): Double = GeoDistance.haversineMeters(from, to)

    /** Soma dos trechos na ordem da rota. */
    fun totalMeters(points: List<Coordinate>): Double =
        points.zipWithNext { a, b -> meters(a, b) }.sum()

    /** "350 m em linha reta" ou "1,2 km em linha reta". */
    fun label(meters: Double): String = "${formatDistance(meters)} em linha reta"

    fun formatDistance(meters: Double): String {
        val safe = meters.coerceAtLeast(0.0)
        // Arredonda antes de escolher a unidade: 996 m vira "1 km", nao "1000 m".
        val roundedMeters = (safe / 10.0).roundToLong() * 10
        if (roundedMeters < 1_000L) return "$roundedMeters m"
        val tenths = (safe / 100.0).roundToLong()
        val whole = tenths / 10
        val decimal = tenths % 10
        return if (decimal == 0L) "$whole km" else "$whole,$decimal km"
    }
}
