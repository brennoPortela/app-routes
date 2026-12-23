package com.xateenergia.vendedoresminum.backend.visita

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

class NoteFormatterTest {

    private val comment = VisitComment(
        visitId = "3f6b1c2e-0000-4000-8000-000000000001",
        clienteId = 42,
        vendedor = "Ana Souza",
        dataHora = Instant.parse("2026-12-23T17:05:00Z"),
        comentario = "Cliente pediu proposta"
    )

    @Test
    fun nota_com_data_de_brasilia_vendedor_comentario_e_codigo() {
        assertEquals(
            "Visita de campo em 23/12/2026 às 14:05 (horário de Brasília).\n" +
                "Vendedor: Ana Souza.\n" +
                "Comentário: Cliente pediu proposta.\n" +
                "Código da visita: 3f6b1c2e-0000-4000-8000-000000000001.",
            NoteFormatter.format(comment)
        )
    }

    @Test
    fun comentario_que_ja_termina_com_pontuacao_nao_ganha_outro_ponto() {
        val text = NoteFormatter.format(comment.copy(comentario = "Voltar amanhã!"))
        assertFalse("amanhã!." in text)
    }

    @Test
    fun html_vira_texto_puro() {
        val clean = NoteFormatter.plain("<b>oi</b><script>alert(1)</script>", 4000)

        assertEquals("‹b›oi‹/b›‹script›alert(1)‹/script›", clean)
        assertFalse('<' in NoteFormatter.format(comment.copy(comentario = clean)))
    }

    @Test
    fun remove_caracteres_de_controle_e_respeita_o_limite() {
        assertEquals("linha 1\nlinha 2", NoteFormatter.plain("  linha 1\r\nlinha 2\u0007  ", 4000))
        assertEquals(10, NoteFormatter.plain("x".repeat(50), 10).length)
    }

    private val now = Instant.parse("2026-12-23T18:00:00Z")

    private fun request(
        visitId: String = comment.visitId,
        dataHora: String = "2026-12-23T14:05:00-03:00",
        comentario: String = "Cliente pediu proposta",
        clienteId: Long? = 42
    ) = VisitCommentRequest(visitId, clienteId, "Ana Souza", dataHora, comentario)

    @Test
    fun pedido_valido_vira_comentario_com_o_instante_certo() {
        val valid = assertIs<Validation.Valid>(request().validate(comment.visitId, now))
        assertEquals(comment, valid.comment)
    }

    @Test
    fun pedidos_invalidos_sao_recusados() {
        assertIs<Validation.Invalid>(request().validate("outro-id-0000", now))
        assertIs<Validation.Invalid>(request(visitId = "x").validate("x", now))
        assertIs<Validation.Invalid>(request(comentario = "   ").validate(comment.visitId, now))
        assertIs<Validation.Invalid>(request(dataHora = "23/12/2026 14:05").validate(comment.visitId, now))
        assertIs<Validation.Invalid>(request(dataHora = "2026-12-26T14:05:00-03:00").validate(comment.visitId, now))
        assertIs<Validation.Invalid>(request(clienteId = 0).validate(comment.visitId, now))
    }
}
