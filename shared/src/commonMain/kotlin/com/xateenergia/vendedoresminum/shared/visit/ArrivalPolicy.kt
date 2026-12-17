package com.xateenergia.vendedoresminum.shared.visit

/**
 * Confere se o vendedor esta no cliente na hora do check-in, pela distancia em
 * linha reta (Haversine) e pela precisao do GPS.
 *
 * O check-in nunca e bloqueado: fora do raio ou com GPS ruim ele segue com um
 * aviso, e a distancia e a precisao ficam registradas na visita.
 */
object ArrivalPolicy {
    const val RADIUS_METERS = 150.0
    const val MAX_ACCURACY_METERS = 50.0

    fun evaluate(distanceMeters: Double?, accuracyMeters: Double?): ArrivalCheck = when {
        distanceMeters == null -> ArrivalCheck.NoLocation
        accuracyMeters == null || accuracyMeters > MAX_ACCURACY_METERS ->
            ArrivalCheck.Imprecise(distanceMeters, accuracyMeters)
        distanceMeters <= RADIUS_METERS -> ArrivalCheck.Inside(distanceMeters)
        else -> ArrivalCheck.Outside(distanceMeters)
    }
}

sealed interface ArrivalCheck {
    /** Dentro do raio, com GPS confiavel. */
    data class Inside(val distanceMeters: Double) : ArrivalCheck

    /** GPS confiavel, mas longe do cliente. */
    data class Outside(val distanceMeters: Double) : ArrivalCheck

    /** Ha posicao, mas a precisao e ruim (ou desconhecida): a distancia nao e confiavel. */
    data class Imprecise(val distanceMeters: Double, val accuracyMeters: Double?) : ArrivalCheck

    /** Sem posicao do GPS. */
    data object NoLocation : ArrivalCheck

    /** true quando o check-in segue com aviso. */
    val needsWarning: Boolean get() = this !is Inside
}
