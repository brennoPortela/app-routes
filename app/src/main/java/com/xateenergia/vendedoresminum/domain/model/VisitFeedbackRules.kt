package com.xateenergia.vendedoresminum.domain.model

/**
 * Regra do texto "Como foi a visita?" (ou do motivo do não atendimento),
 * exigido para encerrar a visita. A ficha e o ViewModel usam a mesma regra.
 *
 * - Pelo menos 20 letras ou números: espaços e pontuação não contam.
 * - Pelo menos 3 palavras de 2 letras ou mais.
 * - Pelo menos 5 letras ou números diferentes, para barrar "aaaa aaaa aaaa".
 */
object VisitFeedbackRules {
    const val MIN_CHARACTERS = 20
    const val MIN_WORDS = 3
    const val MIN_DISTINCT_CHARACTERS = 5

    fun check(text: String): VisitFeedbackCheck {
        val characters = text.filter(Char::isLetterOrDigit)
        val words = text
            .split { !it.isLetterOrDigit() }
            .count { it.length >= 2 }
        val distinct = characters.lowercase().toSet().size
        val problem = when {
            characters.length < MIN_CHARACTERS -> {
                val missing = MIN_CHARACTERS - characters.length
                "Escreva pelo menos $MIN_CHARACTERS letras ou números (faltam $missing)."
            }
            words < MIN_WORDS -> "Use pelo menos $MIN_WORDS palavras para descrever a visita."
            distinct < MIN_DISTINCT_CHARACTERS -> "Descreva a visita sem repetir a mesma letra."
            else -> null
        }
        return VisitFeedbackCheck(characterCount = characters.length, wordCount = words, problem = problem)
    }

    private fun String.split(isSeparator: (Char) -> Boolean): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        for (char in this) {
            if (isSeparator(char)) {
                if (current.isNotEmpty()) parts += current.toString()
                current.clear()
            } else {
                current.append(char)
            }
        }
        if (current.isNotEmpty()) parts += current.toString()
        return parts
    }
}

data class VisitFeedbackCheck(
    val characterCount: Int,
    val wordCount: Int,
    /** O que falta para o texto valer, em linguagem do vendedor; null quando vale. */
    val problem: String?
) {
    val isValid: Boolean get() = problem == null
}
