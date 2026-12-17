package com.xateenergia.vendedoresminum.shared.route

/**
 * Fatiamento de uma rota para a Routes API no plano Essentials: ate 10 paradas
 * intermediarias por chamada (12 pontos com origem e destino). Quase toda rota
 * cabe numa chamada so; as maiores viram trechos encadeados.
 */
object RouteChunking {
    const val ESSENTIALS_MAX_INTERMEDIATES = 10
    const val ESSENTIALS_MAX_POINTS = ESSENTIALS_MAX_INTERMEDIATES + 2

    /**
     * Divide os pontos em trechos de ate [maxPoints]. Cada trecho comeca no ultimo
     * ponto do anterior, para a linha seguir sem cortes.
     * Exemplo: 25 pontos viram 3 trechos (pontos 1-12, 12-23 e 23-25).
     */
    fun <T> split(points: List<T>, maxPoints: Int = ESSENTIALS_MAX_POINTS): List<List<T>> {
        require(maxPoints >= 2) { "Cada trecho precisa de pelo menos dois pontos." }
        if (points.size <= maxPoints) return listOf(points)
        val chunks = mutableListOf<List<T>>()
        var start = 0
        while (start < points.lastIndex) {
            val end = minOf(start + maxPoints - 1, points.lastIndex)
            chunks += points.subList(start, end + 1)
            start = end
        }
        return chunks
    }
}
