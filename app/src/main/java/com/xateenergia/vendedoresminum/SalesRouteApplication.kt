package com.xateenergia.vendedoresminum

import android.app.Application
import com.xateenergia.vendedoresminum.utils.CrashLog
import dagger.hilt.android.HiltAndroidApp

/**
 * O mapa e a navegacao do Google leem a chave do manifesto, entao nao ha
 * SDK de mapa para iniciar aqui.
 */
@HiltAndroidApp
class SalesRouteApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.installIfDebuggable(this)
    }
}
