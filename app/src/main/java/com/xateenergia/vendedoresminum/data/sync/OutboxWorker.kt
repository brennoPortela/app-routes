package com.xateenergia.vendedoresminum.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.OutboxProcessor
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

/**
 * Envia a fila do campo. Roda so com internet; se algum item falhar, o
 * WorkManager tenta de novo com espera crescente (30 s, 1 min, 2 min...).
 */
class OutboxWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun fieldVisitRepository(): FieldVisitRepository
        fun outboxProcessor(): OutboxProcessor
    }

    override suspend fun doWork(): Result {
        val dependencies = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        dependencies.fieldVisitRepository().repairOutbox()
        val result = dependencies.outboxProcessor().runOnce()
        return if (result.failed > 0) Result.retry() else Result.success()
    }
}

object OutboxScheduler {
    private const val UNIQUE_WORK = "fila-de-envio"

    /** Pede um envio. Se ja houver um rodando, este entra logo depois dele. */
    fun schedule(context: Context) {
        val request = OneTimeWorkRequestBuilder<OutboxWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(UNIQUE_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }
}
