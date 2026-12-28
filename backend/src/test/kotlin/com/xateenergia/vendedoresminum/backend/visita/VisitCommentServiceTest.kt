package com.xateenergia.vendedoresminum.backend.visita

import com.xateenergia.vendedoresminum.backend.odoo.OdooException
import com.xateenergia.vendedoresminum.backend.odoo.OdooException.Kind
import com.xateenergia.vendedoresminum.backend.odoo.OdooLead
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentService.SubmitResult
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

class VisitCommentServiceTest {

    private val odoo = FakeOdooClient()
    private val clock = Clock.fixed(Instant.parse("2026-12-23T17:30:00Z"), ZoneOffset.UTC)

    private fun TestScope.service(postNotes: Boolean = true, maxAttempts: Int = 6) = VisitCommentService(
        odoo = odoo,
        store = InMemoryVisitCommentStore(),
        scope = backgroundScope,
        postNotes = postNotes,
        clock = clock,
        maxAttemptsPerRound = maxAttempts,
        backoff = { 1.seconds },
        quickWait = 3.seconds
    )

    private fun comment(
        visitId: String = "3f6b1c2e-0000-4000-8000-000000000001",
        clienteId: Long? = 42,
        texto: String = "Cliente pediu proposta"
    ) = VisitComment(
        visitId = visitId,
        clienteId = clienteId,
        vendedor = "Ana Souza",
        dataHora = Instant.parse("2026-12-23T17:05:00Z"),
        comentario = texto
    )

    @Test
    fun posta_a_nota_no_lead_e_guarda_o_id_da_mensagem() = runTest {
        val service = service()

        val result = service.submit(comment())

        assertIs<SubmitResult.Accepted>(result)
        assertEquals(SendStatus.ENVIADO, result.record.status)
        assertEquals(1001, result.record.odooMessageId)
        assertEquals(1, result.record.attempts)
        val note = odoo.notes.single()
        assertEquals("crm.lead", note.model)
        assertEquals(42, note.recordId)
        assertTrue("Cliente pediu proposta." in note.body)
        assertTrue("Ana Souza" in note.body)
        assertTrue("23/12/2026 às 14:05" in note.body)
    }

    @Test
    fun reenvio_do_mesmo_visitId_nao_duplica_a_nota() = runTest {
        val service = service()

        service.submit(comment())
        val again = service.submit(comment())
        advanceUntilIdle()

        assertEquals(SendStatus.ENVIADO, again.record.status)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun reenvio_com_outro_nome_de_vendedor_nao_e_conflito() = runTest {
        val service = service()

        service.submit(comment())
        val again = service.submit(comment().copy(vendedor = "Ana S."))

        assertIs<SubmitResult.Accepted>(again)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun conteudo_diferente_no_mesmo_visitId_e_conflito() = runTest {
        val service = service()

        service.submit(comment())
        val other = service.submit(comment(texto = "Outro texto"))

        assertIs<SubmitResult.Conflict>(other)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun lead_inexistente_no_odoo_vira_erro_definitivo() = runTest {
        val service = service()

        val result = service.submit(comment(clienteId = 999))
        service.submit(comment(clienteId = 999))
        advanceUntilIdle()

        assertEquals(SendStatus.ERRO, result.record.status)
        assertFalse(result.record.temporary)
        assertTrue("999" in result.record.error.orEmpty())
        assertTrue(odoo.notes.isEmpty())
        assertEquals(1, odoo.findCalls, "erro definitivo nao tenta de novo sozinho")
    }

    @Test
    fun erro_5xx_tenta_de_novo_com_espera_e_envia() = runTest {
        val service = service()
        repeat(2) { odoo.postFailures += OdooException(Kind.SERVER, "Odoo indisponivel (HTTP 503)") }

        service.submit(comment())
        advanceUntilIdle()

        val record = service.get(comment().visitId)!!
        assertEquals(SendStatus.ENVIADO, record.status)
        assertEquals(3, record.attempts)
        assertNull(record.error)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun chave_recusada_nao_tenta_de_novo() = runTest {
        val service = service()
        odoo.findFailure = OdooException(Kind.AUTH, "O Odoo recusou o usuario ou a chave de API")

        val result = service.submit(comment())
        advanceUntilIdle()

        assertEquals(SendStatus.ERRO, result.record.status)
        assertFalse(result.record.temporary)
        assertEquals(1, result.record.attempts)
        assertEquals(1, odoo.findCalls)
    }

    @Test
    fun tentativas_esgotadas_ficam_erro_temporario_e_voltam_no_reenvio_do_app() = runTest {
        val service = service(maxAttempts = 2)
        repeat(2) { odoo.postFailures += OdooException(Kind.NETWORK, "Sem resposta do Odoo") }

        service.submit(comment())
        advanceUntilIdle()
        val failed = service.get(comment().visitId)!!
        assertEquals(SendStatus.ERRO, failed.status)
        assertTrue(failed.temporary)
        assertTrue("tentativas esgotadas" in failed.error.orEmpty())

        val retried = service.submit(comment())
        advanceUntilIdle()

        assertEquals(SendStatus.ENVIADO, retried.record.status)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun resposta_perdida_do_odoo_nao_duplica_a_nota() = runTest {
        val service = service()
        odoo.failAfterPosting = OdooException(Kind.NETWORK, "Sem resposta do Odoo")

        service.submit(comment())
        advanceUntilIdle()

        val record = service.get(comment().visitId)!!
        assertEquals(SendStatus.ENVIADO, record.status)
        assertEquals(1001, record.odooMessageId)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun backend_reiniciado_nao_duplica_a_nota() = runTest {
        // Mesmo Odoo, lista nova: e o que acontece quando a instancia reinicia.
        val first = service().submit(comment())
        assertEquals(SendStatus.ENVIADO, first.record.status)

        val afterRestart = service().submit(comment())

        assertEquals(SendStatus.ENVIADO, afterRestart.record.status)
        assertEquals(first.record.odooMessageId, afterRestart.record.odooMessageId)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun cliente_sem_vinculo_fica_pendente_e_envia_quando_o_id_chega() = runTest {
        val service = service()

        val pending = service.submit(comment(clienteId = null))
        assertEquals(SendStatus.PENDENTE_VINCULO, pending.record.status)
        assertEquals(0, odoo.findCalls)

        val linked = service.submit(comment(clienteId = 42))
        advanceUntilIdle()

        assertEquals(SendStatus.ENVIADO, linked.record.status)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun sem_postar_notas_confere_o_cliente_e_fica_simulado() = runTest {
        val service = service(postNotes = false)

        val result = service.submit(comment())

        assertEquals(SendStatus.SIMULADO, result.record.status)
        assertEquals(1, odoo.findCalls)
        assertTrue(odoo.notes.isEmpty())
    }

    @Test
    fun reprocessar_depois_de_corrigir_a_causa() = runTest {
        val service = service()
        service.submit(comment(clienteId = 999))
        odoo.leads[999] = OdooLead(999, "Lead corrigido", null)

        val record = service.reprocess(comment().visitId)

        assertEquals(SendStatus.ENVIADO, record?.status)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun lista_por_status() = runTest {
        val service = service()
        service.submit(comment())
        service.submit(comment(visitId = "3f6b1c2e-0000-4000-8000-000000000002", clienteId = 999))

        assertEquals(1, service.list(SendStatus.ERRO).size)
        assertEquals(2, service.list(null).size)
    }
}
