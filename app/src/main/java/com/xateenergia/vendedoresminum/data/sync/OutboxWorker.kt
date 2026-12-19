package com.xateenergia.vendedoresminum.data.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.OutboxProcessor
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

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

    override suspend fun doWork(): Result = try {
        val dependencies = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        dependencies.fieldVisitRepository().repairOutbox()
        val result = dependencies.outboxProcessor().runOnce()
        if (result.failed > 0) Result.retry() else Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Erro no banco ou inesperado: tenta de novo depois em vez de desistir.
        Log.w("OutboxWorker", "Falha ao processar a fila", e)
        Result.retry()
    }
}

object OutboxScheduler {
    private const val UNIQUE_WORK = "fila-de-envio"
    private const val PERIODIC_WORK = "fila-de-envio-periodica"

    private val onlyWithInternet = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /**
     * Pede um envio agora. Se ja houver um na fila ou rodando, fica so ele
     * (KEEP): o envio roda ate a fila esvaziar, entao pega o item novo tambem.
     *
     * Antes era APPEND_OR_REPLACE: cada pedido esperava o anterior terminar com
     * sucesso. Com o envio falhando (servidor fora), os pedidos se acumulavam
     * sem fim e um item novo esperava horas atras da espera crescente.
     */
    fun schedule(context: Context) {
        val request = OneTimeWorkRequestBuilder<OutboxWorker>()
            .setConstraints(onlyWithInternet)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.enqueueUniqueWork(UNIQUE_WORK, ExistingWorkPolicy.KEEP, request)
        // Rede de seguranca: a cada hora, com internet, confere a fila.
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<OutboxWorker>(1, TimeUnit.HOURS)
                .setConstraints(onlyWithInternet)
                .build()
        )
    }
}
