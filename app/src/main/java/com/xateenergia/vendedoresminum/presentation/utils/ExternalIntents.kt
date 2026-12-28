package com.xateenergia.vendedoresminum.presentation.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log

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
}
