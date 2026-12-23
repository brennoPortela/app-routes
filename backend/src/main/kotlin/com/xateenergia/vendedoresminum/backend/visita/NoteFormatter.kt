package com.xateenergia.vendedoresminum.backend.visita

import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Texto da nota que vai para o historico do cliente no Odoo.
 *
 * Vai como texto puro: o Odoo 18 escapa o texto que chega pela API (nao vira
 * HTML). Mesmo assim `<` e `>` sao trocados por `‹` e `›`, para nenhuma tag
 * passar se esse comportamento mudar. Cada linha termina com pontuacao para a
 * nota continuar legivel se o Odoo juntar as linhas num paragrafo so.
 *
 * A ultima linha leva o codigo da visita: e por ele que o backend acha uma nota
 * ja postada e nao duplica quando a resposta do Odoo se perde.
 */
object NoteFormatter {
    val ZONE: ZoneId = ZoneId.of("America/Sao_Paulo")
    const val MAX_COMMENT = 4000
    private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")

    fun format(comment: VisitComment): String = buildString {
        append("Visita de campo em ")
            .append(DATE.format(comment.dataHora.atZone(ZONE)))
            .append(" (horário de Brasília).\n")
        append("Vendedor: ").append(sentence(comment.vendedor)).append('\n')
        append("Comentário: ").append(sentence(comment.comentario)).append('\n')
        append("Código da visita: ").append(comment.visitId).append('.')
    }

    /** Texto puro: sem caracteres de controle nem `<` `>`, aparado e com limite de tamanho. */
    fun plain(text: String, max: Int): String =
        text.replace("\r\n", "\n")
            .replace('\r', '\n')
            .filter { it == '\n' || !it.isISOControl() }
            .replace('<', '‹')
            .replace('>', '›')
            .trim()
            .take(max)
            .trim()

    private fun sentence(text: String): String =
        if (text.lastOrNull() in setOf('.', '!', '?', '…')) text else "$text."
}
