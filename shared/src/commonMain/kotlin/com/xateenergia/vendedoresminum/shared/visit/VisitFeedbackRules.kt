package com.xateenergia.vendedoresminum.shared.visit

/**
 * Regra do texto "Como foi a visita?", exigido para fazer o check-out.
 * A tela e o registro usam a mesma regra; o texto ditado conta igual ao digitado.
 *
 * - Pelo menos 15 letras ou números: espaços e pontuação não contam.
 * - Pelo menos 3 palavras de 2 letras ou mais.
 * - Pelo menos 5 letras ou números diferentes, para barrar "aaaa aaaa aaaa".
 */
object VisitFeedbackRules {
    const val MIN_CHARACTERS = 15
    const val MIN_WORDS = 3
    const val MIN_DISTINCT_CHARACTERS = 5

    fun check(text: String): VisitFeedbackCheck {
        val characters = text.filter(Char::isLetterOrDigit)
        val words = text
            .splitWhere { !it.isLetterOrDigit() }
            .count { it.length >= 2 }
        val distinct = characters.lowercase().toSet().size
        val missing = (MIN_CHARACTERS - characters.length).coerceAtLeast(0)
        val problem = when {
            missing == 1 -> "Falta 1 caractere"
            missing > 1 -> "Faltam $missing caracteres"
            words < MIN_WORDS -> "Escreva pelo menos $MIN_WORDS palavras"
            distinct < MIN_DISTINCT_CHARACTERS -> "Use palavras variadas"
            else -> null
        }
        return VisitFeedbackCheck(
            characterCount = characters.length,
            wordCount = words,
            missingCharacters = missing,
            problem = problem
        )
    }

    private fun String.splitWhere(isSeparator: (Char) -> Boolean): List<String> {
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
    /** Letras ou números que ainda faltam para o mínimo; 0 quando já chegou. */
    val missingCharacters: Int,
    /** O que falta para o texto valer, em linguagem do vendedor; null quando vale. */
    val problem: String?
) {
    val isValid: Boolean get() = problem == null
}
