package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import com.xateenergia.vendedoresminum.shared.route.RouteStop
import com.xateenergia.vendedoresminum.shared.visit.StopEvent
import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import com.xateenergia.vendedoresminum.shared.visit.StopTransition
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
    fun parada_guardada_e_reconhecida_sem_apagar_o_medidor() = runTest {
        assertFalse(repository.hasStop(route, stop))
        importOneStop()

        assertTrue(repository.hasStop(route, stop))
        assertFalse(repository.hasStop(route, "outra"))
        assertEquals("MED-4471", repository.observeRoute(route).first().single().stop.meterCode)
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

    @Test
    fun retorno_ao_cliente_ausente_gera_um_segundo_envio_sem_mexer_na_ausencia() = runTest {
        importOneStop()
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))
        val absencePhoto = assertIs<PhotoResult.Added>(repository.addPhoto(route, stop, "/fotos/fechado.jpg"))
        repository.apply(route, stop, StopEvent.MarkAbsent(StopReason.PLACE_CLOSED, null, atMillis = 1_000))
        val absenceKey = VisitRecord.keyFor(route, stop)
        val absenceJson = outbox.rows.value.getValue(absenceKey).payloadJson

        val back = repository.apply(route, stop, StopEvent.CheckIn(atMillis = 50_000))
        assertIs<StopTransition.Changed>(back)
        assertEquals(2, repository.progressOf(route, stop).attempt)

        // A nova tentativa tem as proprias 3 fotos; a foto da ausencia nao sai nem conta.
        assertTrue(repository.observePhotos(route, stop).first().isEmpty())
        assertFalse(repository.removePhoto(absencePhoto.photoId))
        repeat(3) { assertIs<PhotoResult.Added>(repository.addPhoto(route, stop, "/fotos/volta-$it.jpg")) }
        assertEquals(PhotoResult.LimitReached, repository.addPhoto(route, stop, "/fotos/extra.jpg"))

        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 60_000))

        assertEquals(2, outbox.rows.value.size)
        assertEquals(absenceJson, outbox.rows.value.getValue(absenceKey).payloadJson)
        val absence = VisitRecord.fromJson(absenceJson)
        assertEquals("absent", absence.outcome)
        assertEquals(1, absence.attempt)
        assertEquals(listOf(absencePhoto.photoId), absence.photoIds)

        val visit = VisitRecord.fromJson(outbox.rows.value.getValue(VisitRecord.keyFor(route, stop, 2)).payloadJson)
        assertEquals("visited", visit.outcome)
        assertEquals(2, visit.attempt)
        assertEquals("visit:$route:$stop:2", visit.recordId)
        assertEquals(10L, visit.staySeconds)
        assertEquals(3, visit.photoIds.size)
        assertFalse(absencePhoto.photoId in visit.photoIds)
    }

    @Test
    fun envio_mostrado_na_parada_e_o_da_tentativa_atual() = runTest {
        importOneStop()
        repository.apply(route, stop, StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, null, atMillis = 1))
        outbox.markSent(VisitRecord.keyFor(route, stop), OutboxStatus.SENT.wireValue, atMillis = 2)
        assertEquals(StopSyncState.SENT, repository.observeRoute(route).first().single().sync)

        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 3))
        // A ausencia ja foi enviada; a volta ainda esta aberta, sem nada na fila.
        assertNull(repository.observeRoute(route).first().single().sync)

        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 4))
        assertEquals(StopSyncState.PENDING, repository.observeRoute(route).first().single().sync)
    }

    @Test
    fun reparo_usa_a_chave_da_tentativa_atual() = runTest {
        repository.apply(route, stop, StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, null, atMillis = 1))
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 2))
        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 3))
        outbox.rows.value = outbox.rows.value - VisitRecord.keyFor(route, stop, 2)

        assertEquals(1, repository.repairOutbox())
        assertEquals(0, repository.repairOutbox())
        assertEquals(
            setOf(VisitRecord.keyFor(route, stop), VisitRecord.keyFor(route, stop, 2)),
            outbox.rows.value.keys
        )
    }

    @Test
    fun foto_sai_antes_do_check_out_e_fica_depois_dele() = runTest {
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))
        val first = assertIs<PhotoResult.Added>(repository.addPhoto(route, stop, "/fotos/1.jpg"))
        val second = assertIs<PhotoResult.Added>(repository.addPhoto(route, stop, "/fotos/2.jpg"))

        assertTrue(repository.removePhoto(first.photoId))
        assertFalse(repository.removePhoto("nao-existe"))

        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 1_000))

        // A foto ja esta no registro da fila: tirar agora deixaria o registro errado.
        assertFalse(repository.removePhoto(second.photoId))
        assertEquals(listOf(second.photoId), photos.rows.value.map { it.id })
        assertEquals(listOf(second.photoId), VisitRecord.fromJson(outbox.rows.value.values.single().payloadJson).photoIds)
    }

    @Test
    fun check_in_em_paralelo_mantem_o_primeiro_horario() = runTest {
        val results = listOf(5_000L, 9_000L)
            .map { at -> async { repository.apply(route, stop, StopEvent.CheckIn(atMillis = at)) } }
            .awaitAll()

        assertEquals(1, results.count { it is StopTransition.Changed })
        assertEquals(1, progress.writes)
        assertEquals(5_000, repository.progressOf(route, stop).checkInAtMillis)
    }

    @Test
    fun cronometro_continua_depois_de_reabrir_o_app() = runTest {
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 10_000))
        // App fechado e aberto de novo: outro repositorio sobre o mesmo banco.
        val reopened = FieldVisitRepository(stops, progress, drafts, photos, outbox, now = { clock }, newId = { "x" })

        val checkInAt = reopened.progressOf(route, stop).checkInAtMillis
        assertEquals(10_000L, checkInAt)
        assertEquals(50L, com.xateenergia.vendedoresminum.shared.visit.StayTimer.elapsedSeconds(checkInAt!!, 60_000))
    }

    @Test
    fun envio_que_falhou_aparece_como_falha_e_continua_na_fila() = runTest {
        importOneStop()
        repository.apply(route, stop, StopEvent.CheckIn(atMillis = 0))
        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 1_000))

        OutboxProcessor(outbox, { _, _, _ -> SendResult.Retry("Sem internet") }, now = { clock }).runOnce()

        assertEquals(StopSyncState.FAILED, repository.observeRoute(route).first().single().sync)
        assertEquals(OutboxStatus.PENDING.wireValue, outbox.rows.value.values.single().status)
    }

    @Test
    fun parada_pulada_volta_com_desfazer_e_ai_aceita_check_in() = runTest {
        repository.apply(route, stop, StopEvent.Skip(StopReason.PLACE_CLOSED, note = null))
        assertIs<StopTransition.Rejected>(repository.apply(route, stop, StopEvent.CheckIn(atMillis = 1)))

        repository.apply(route, stop, StopEvent.UndoSkip)

        assertIs<StopTransition.Changed>(repository.apply(route, stop, StopEvent.CheckIn(atMillis = 2)))
        repository.apply(route, stop, StopEvent.CheckOut(feedback, atMillis = 3))
        assertEquals("visited", VisitRecord.fromJson(outbox.rows.value.values.single().payloadJson).outcome)
    }

    private suspend fun closeAsAbsent() =
        repository.apply(route, stop, StopEvent.MarkAbsent(StopReason.CLIENT_ABSENT, note = null, atMillis = 9_000))

    @Test
    fun visita_encerrada_leva_o_id_do_lead_da_parada() = runTest {
        repository.importRoute(
            route,
            listOf(RouteStop(id = stop, order = 1, coordinate = Coordinate(-3.73, -38.52), odooLeadId = 58_680))
        )

        closeAsAbsent()

        val record = VisitRecord.fromJson(outbox.rows.value.values.single().payloadJson)
        assertEquals(58_680L, record.odooLeadId)
        assertEquals(58_680L, repository.leadIdOf(route, stop))
    }

    @Test
    fun visita_sem_vinculo_volta_para_a_fila_quando_o_lead_chega() = runTest {
        importOneStop()
        closeAsAbsent()
        val id = outbox.rows.value.keys.single()
        outbox.markStopped(id, OutboxStatus.UNLINKED.wireValue, null, clock)
        assertEquals(StopSyncState.UNLINKED, repository.observeRoute(route).first().single().sync)

        repository.importRoute(
            route,
            listOf(RouteStop(id = stop, order = 1, coordinate = Coordinate(-3.73, -38.52), odooLeadId = 7))
        )

        assertEquals(StopSyncState.PENDING, repository.observeRoute(route).first().single().sync)
    }

    @Test
    fun visita_recusada_aparece_no_resumo_e_volta_quando_pedem_reenvio() = runTest {
        importOneStop()
        closeAsAbsent()
        outbox.markStopped(outbox.rows.value.keys.single(), OutboxStatus.REJECTED.wireValue, "Lead inexistente", clock)

        val summary = repository.observeOutboxSummary().first()
        assertEquals(OutboxSummary(pending = 0, rejected = 1, unlinked = 0, lastError = "Lead inexistente"), summary)

        assertEquals(1, repository.retryRejected())
        assertEquals(1, repository.observeOutboxSummary().first().pending)
    }
}
