package com.xateenergia.vendedoresminum.utils

import android.content.Context
import android.content.pm.ApplicationInfo

/** true no APK de debug. Usado para mostrar o modo de teste, que nunca aparece no release. */
fun Context.isDebuggableBuild(): Boolean =
    applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
