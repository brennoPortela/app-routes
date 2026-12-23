package com.xateenergia.vendedoresminum.presentation.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import com.xateenergia.vendedoresminum.domain.model.Coordinate

object ExternalIntents {
    private const val TAG = "ExternalIntents"

    fun dial(context: Context, phone: String?) {
        val cleanPhone = phone?.trim().orEmpty()
        if (cleanPhone.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao abrir discador", e)
        }
    }

    /** Tela do app nos ajustes do Android: e onde se libera uma permissao ja negada. */
    fun openAppSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "Erro ao abrir os ajustes do app", e)
        }
    }

    fun openMap(context: Context, coordinate: Coordinate, label: String? = null) {
        val encodedLabel = Uri.encode(label ?: "Destino")
        val uri = Uri.parse("geo:${coordinate.latitude},${coordinate.longitude}?q=${coordinate.latitude},${coordinate.longitude}($encodedLabel)")
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao abrir mapa", e)
        }
    }

    /**
     * Abre a navegacao curva a curva do app Google Maps ate a coordenada.
     * Sem o Maps instalado, abre o link de rotas do Google (navegador ou outro app).
     * Nenhum dos dois usa a chave do app nem gera cobranca na Google Maps Platform.
     * Devolve false quando nada conseguiu abrir.
     */
    fun navigate(context: Context, coordinate: Coordinate): Boolean {
        val point = "${coordinate.latitude},${coordinate.longitude}"
        val mapsApp = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$point&mode=d"))
            .setPackage("com.google.android.apps.maps")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val mapsUrl = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$point&travelmode=driving&dir_action=navigate")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Sem resolveActivity: no Android 11+ ele nao enxerga o Maps sem <queries> no manifesto.
        for (intent in listOf(mapsApp, mapsUrl)) {
            try {
                context.startActivity(intent)
                return true
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "Nada abre ${intent.data}", e)
            } catch (e: SecurityException) {
                Log.e(TAG, "Erro ao abrir navegação", e)
            }
        }
        return false
    }

    /**
     * Abre o Google Maps com uma rota definida por uma lista de coordenadas (origem + destinos).
     * O último ponto é considerado o destino final.
     * Adiciona &dir_action=navigate para iniciar a navegação automaticamente.
     */
    fun openRouteInGoogleMaps(context: Context, waypoints: List<Coordinate>) {
        if (waypoints.size < 2) {
            Log.w(TAG, "openRouteInGoogleMaps: menos de 2 pontos, ignorando")
            return
        }

        // Remove duplicatas consecutivas
        val uniqueWaypoints = waypoints
            .distinctBy { "${it.latitude},${it.longitude}" }
            .let { list ->
                if (list.size < 2) return
                list
            }

        val origin = uniqueWaypoints.first()
        val destination = uniqueWaypoints.last()
        // A lista de waypoints intermediários: exclui origem e destino
        val intermediates = if (uniqueWaypoints.size > 2) uniqueWaypoints.drop(1).dropLast(1) else emptyList()

        val baseUrl = "https://www.google.com/maps/dir/?api=1"
        val originParam = "origin=${origin.latitude},${origin.longitude}"
        val destinationParam = "destination=${destination.latitude},${destination.longitude}"
        val waypointsParam = if (intermediates.isNotEmpty()) {
            val waypointsStr = intermediates.joinToString("|") { "${it.latitude},${it.longitude}" }
            "&waypoints=$waypointsStr"
        } else ""

        // Parâmetro para iniciar navegação imediatamente
        val navigateParam = "&dir_action=navigate"

        val url = "$baseUrl&$originParam&$destinationParam$waypointsParam&travelmode=driving$navigateParam"
        Log.d(TAG, "Abrindo rota no Google Maps com navegação automática: $url")

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao abrir rota no Google Maps", e)
            // Fallback: abre apenas com o destino
            openMap(context, destination, "Destino")
        }
    }
}