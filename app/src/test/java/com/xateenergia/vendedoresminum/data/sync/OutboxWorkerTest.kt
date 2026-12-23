package com.xateenergia.vendedoresminum.data.sync

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.xateenergia.vendedoresminum.shared.field.OutboxProcessor
import com.xateenergia.vendedoresminum.shared.field.OutboxRunResult
import com.xateenergia.vendedoresminum.shared.field.OutboxStatus
import com.xateenergia.vendedoresminum.shared.field.SendResult
import com.xateenergia.vendedoresminum.shared.field.SyncGateway
import com.xateenergia.vendedoresminum.shared.field.db.OutboxDao
import com.xateenergia.vendedoresminum.shared.field.db.OutboxEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Application simples: a do app inicia o Hilt e o WorkManager de verdade. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class OutboxWorkerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun run(queue: suspend () -> OutboxRunResult): ListenableWorker.Result = runBlocking {
        TestListenableWorkerBuilder<OutboxWorker>(context)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters
                ): ListenableWorker = OutboxWorker(appContext, workerParameters, queue)
            })
            .build()
            .doWork()
    }

    @Test
    fun sem_rede_tenta_de_novo_e_depois_envia_uma_vez_so() {
        val dao = OneItemOutbox()
        var online = false
        val received = mutableListOf<String>()
        val processor = OutboxProcessor(
            outboxDao = dao,
            gateway = SyncGateway { _, key, _ ->
                if (online) {
                    received += key
                    SendResult.Delivered
                } else {
                    SendResult.Retry("Sem resposta do servidor")
                }
            },
            now = { 1L }
        )

        assertEquals(ListenableWorker.Result.retry(), run(processor::runOnce))
        assertEquals(OutboxStatus.PENDING.wireValue, dao.item.status)

        online = true
        assertEquals(ListenableWorker.Result.success(), run(processor::runOnce))
        assertEquals(ListenableWorker.Result.success(), run(processor::runOnce))

        assertEquals(listOf("visit:r:p"), received)
        assertEquals(OutboxStatus.SENT.wireValue, dao.item.status)
    }

    @Test
    fun visita_recusada_nao_fica_em_nova_tentativa() {
        assertEquals(
            ListenableWorker.Result.success(),
            run { OutboxRunResult(delivered = 0, failed = 0, stopped = 1) }
        )
    }

    @Test
    fun erro_inesperado_nao_derruba_o_app_e_tenta_de_novo() {
        assertEquals(ListenableWorker.Result.retry(), run { error("banco indisponivel") })
    }

    @Test
    fun envio_espera_internet_e_nao_acumula_pedidos() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)

        OutboxScheduler.schedule(context)
        OutboxScheduler.schedule(context)

        val work = WorkManager.getInstance(context).getWorkInfosForUniqueWork(OutboxScheduler.UNIQUE_WORK).get()
        assertEquals(1, work.size)
        assertEquals(WorkInfo.State.ENQUEUED, work.single().state)
        assertEquals(NetworkType.CONNECTED, work.single().constraints.requiredNetworkType)
    }
}

/** Fila com uma visita, em memoria. */
private class OneItemOutbox : OutboxDao {
    var item = OutboxEntity(
        id = "visit:r:p",
        kind = "visit_closed",
        routeId = "r",
        stopId = "p",
        payloadJson = "{}",
        status = OutboxStatus.PENDING.wireValue,
        createdAtMillis = 1,
        updatedAtMillis = 1
    )

    override suspend fun enqueue(item: OutboxEntity) = Unit
    override suspend fun get(id: String): OutboxEntity? = item.takeIf { it.id == id }
    override suspend fun getByStatus(status: String, limit: Int) = listOf(item).filter { it.status == status }
    override fun observeRoute(routeId: String): Flow<List<OutboxEntity>> = emptyFlow()
    override fun observeCount(status: String): Flow<Int> = emptyFlow()
    override suspend fun markSent(id: String, status: String, atMillis: Long) {
        item = item.copy(status = status, sentAtMillis = atMillis)
    }
    override suspend fun markFailed(id: String, error: String, atMillis: Long) {
        item = item.copy(attempts = item.attempts + 1, lastError = error)
    }
    override suspend fun markStopped(id: String, status: String, error: String?, atMillis: Long) {
        item = item.copy(status = status, lastError = error)
    }
    override suspend fun requeueAll(from: String, to: String, atMillis: Long) = 0
    override suspend fun requeueStop(routeId: String, stopId: String, from: String, to: String, atMillis: Long) = 0
    override fun observeLastError(statuses: List<String>): Flow<String?> = emptyFlow()
}
