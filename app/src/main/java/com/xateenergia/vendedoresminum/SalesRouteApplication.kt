package com.xateenergia.vendedoresminum

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * O mapa e a navegacao do Google leem a chave do manifesto, entao nao ha
 * SDK de mapa para iniciar aqui.
 */
@HiltAndroidApp
class SalesRouteApplication : Application()
