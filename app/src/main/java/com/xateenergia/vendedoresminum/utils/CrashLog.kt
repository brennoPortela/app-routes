package com.xateenergia.vendedoresminum.utils

import android.content.Context
import android.content.pm.ApplicationInfo
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Guarda o ultimo travamento do app num arquivo interno, so no build de debug.
 * Substitui o Crashlytics durante o teste em campo: o erro continua no logcat
 * (`adb logcat -b crash`) e tambem fica salvo para ser lido na tela de debug.
 */
object CrashLog {
    private const val FILE_NAME = "ultimo-erro.txt"

    fun installIfDebuggable(context: Context) {
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!debuggable) return
        val file = File(context.filesDir, FILE_NAME)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                file.writeText(format(thread.name, throwable, System.currentTimeMillis()))
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    /** Texto do ultimo travamento, ou null se o app nunca travou neste aparelho. */
    fun lastCrash(context: Context): String? {
        return File(context.filesDir, FILE_NAME).takeIf { it.exists() }?.readText()
    }

    fun format(threadName: String, throwable: Throwable, timestampMillis: Long): String {
        val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
        val time = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR")).format(Date(timestampMillis))
        return "Travamento em $time (thread $threadName)\n$stack"
    }
}
