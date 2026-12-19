package com.xateenergia.vendedoresminum.shared.location

import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

actual interface PlatformLocationProvider : LocationProvider

class AndroidFusedLocationProvider(
    private val fusedLocationProviderClient: FusedLocationProviderClient
) : PlatformLocationProvider {
    override suspend fun getCurrentLocation(): GeoLocation? {
        // Se quem pediu desistir (tela fechada), o GPS para de procurar tambem.
        val cancellation = CancellationTokenSource()
        val location = try {
            fusedLocationProviderClient
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token)
                .await()
        } finally {
            cancellation.cancel()
        }

        return location?.let {
            GeoLocation(
                latitude = it.latitude,
                longitude = it.longitude,
                accuracyMeters = if (it.hasAccuracy()) it.accuracy else null,
                capturedAtMillis = it.time
            )
        }
    }
}
