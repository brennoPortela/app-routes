package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import com.xateenergia.vendedoresminum.shared.route.RouteStop
import com.xateenergia.vendedoresminum.shared.visit.StopEvent
import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import com.xateenergia.vendedoresminum.shared.visit.StopTransition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FieldVisitRepositoryTest {
    private val route = "rota-1"
    private val stop = "p1"
    private val feedback = "Cliente pediu orçamento novo"

    private var clock = 1_000_000L
    private var ids = 0
    private val stops = FakeStopDao()
    private val progress = FakeProgressDao()
    private val drafts = FakeDraftDao()
    private val photos = FakePhotoDao()
    private val outbox = FakeOutboxDao()
    private val repository = FieldVisitRepository(
        stopDao = stops,
        progressDao = progress,
        draftDao = drafts,
        photoDao = photos,
        outboxDao = outbox,
        now = { clock },
        newId = { "foto-${++ids}" }
    )

    private suspend fun importOneStop() = repository.importRoute(
        route,
        listOf(RouteStop(id = stop, order = 1, coordinate = Coordinate(-3.73, -38.52), meterCode = "MED-4471"))
    )

    @Test
    fun parada_parcial_importada_aparece_com_titulo_do_medidor_e_pendente() = runTest {
        importOneStop()

        val state = repository.observeRoute(route).first().single()

        assertEquals("Medidor MED-4471", state.stop.title)
        assertEquals(StopPhase.PENDING, state.progress.phase)
        assertNull(state.sync)
    }

    @Test
    fun check_in_repetido_nao_grava_de_novo_nem_zera_o_cronometro() = runTest {
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 5_000))
        val second = repository.apply(route, stop, StopEvent.CheckIn(atMillis = 9_000))

        assertIs<StopTransition.Unchanged>(second)
        assertEquals(1, progress.writes)
        assertEquals(5_000, repository.progressOf(route, stop).checkInAtMillis)
    }

    @Test
    fun check_out_valido_encerra_entra_na_fila_e_apaga_o_rascunho() = runTest {
        importOneStop()
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))
        repository.saveDraft(route, stop, feedback)

        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 600_000))

        val item = outbox.rows.value.values.single()
        val record = VisitRecord.fromJson(item.payloadJson)
        assertEquals("visit:$route:$stop", item.id)
        assertEquals("visited", record.outcome)
        assertEquals(600L, record.staySeconds)
        assertNull(drafts.rows.value[route to stop])
        assertEquals(StopSyncState.PENDING, repository.observeRoute(route).first().single().sync)
    }

    @Test
    fun check_out_repetido_nao_gera_segundo_envio() = runTest {
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))
        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 1_000))
        val again = repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 2_000))

        assertIs<StopTransition.Unchanged>(again)
        assertEquals(1, outbox.rows.value.size)
    }

    @Test
    fun ausencia_sem_texto_no_outro_e_recusada_e_com_motivo_vai_para_a_fila_sem_cronometro() = runTest {
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))

        val refused = repository.apply(route, stop, StopEvent.MarkAbsent(StopReason.OTHER, note = " ", atMillis = 1))
        assertIs<StopTransition.Rejected>(refused)
        assertTrue(outbox.rows.value.isEmpty())

        repository.apply(route, stop, StopEvent.MarkAbsent(StopReason.PLACE_CLOSED, note = null, atMillis = 2))
        val record = VisitRecord.fromJson(outbox.rows.value.values.single().payloadJson)
        assertEquals("absent", record.outcome)
        assertEquals("place_closed", record.reason)
        assertNull(record.checkInAtMillis)
        assertNull(record.staySeconds)
    }

    @Test
    fun rascunho_aparece_como_rascunho_local_e_parada_encerrada_nao_aceita_rascunho() = runTest {
        importOneStop()
        assertTrue(repository.saveDraft(route, stop, "Cliente"))
        assertEquals(StopSyncState.LOCAL_DRAFT, repository.observeRoute(route).first().single().sync)

        repository.apply(route, stop, StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, null, atMillis = 1))

        assertFalse(repository.saveDraft(route, stop, "texto depois de encerrar"))
    }

    @Test
    fun ate_tres_fotos_e_elas_seguem_no_registro() = runTest {
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))
        repeat(3) { assertIs<PhotoResult.Added>(repository.addPhoto(route, stop, "/fotos/$it.jpg")) }

        assertEquals(PhotoResult.LimitReached, repository.addPhoto(route, stop, "/fotos/extra.jpg"))

        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 1_000))
        val record = VisitRecord.fromJson(outbox.rows.value.values.single().payloadJson)
        assertEquals(listOf("foto-1", "foto-2", "foto-3"), record.photoIds)
        assertEquals(PhotoResult.StopClosed, repository.addPhoto(route, stop, "/fotos/tarde.jpg"))
    }

    @Test
    fun reparo_coloca_na_fila_parada_encerrada_que_ficou_de_fora_uma_vez_so() = runTest {
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))
        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 1_000))
        outbox.rows.value = emptyMap() // simula o app caindo antes de entrar na fila

        assertEquals(1, repository.repairOutbox())
        assertEquals(0, repository.repairOutbox())
        assertEquals(1, outbox.rows.value.size)
    }
}
