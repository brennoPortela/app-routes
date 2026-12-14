package com.xateenergia.vendedoresminum.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitFeedbackRulesTest {
    @Test
    fun aRealDescriptionIsAccepted() {
        val check = VisitFeedbackRules.check("Cliente gostou da proposta, retorno na sexta.")
        assertTrue(check.isValid)
        assertEquals(7, check.wordCount)
    }

    @Test
    fun spacesAndPunctuationDoNotCount() {
        val check = VisitFeedbackRules.check("ok ok ok .......... ok ok ok           ")
        assertFalse(check.isValid)
        assertEquals(12, check.characterCount)
        assertEquals("Escreva pelo menos 20 letras ou números (faltam 8).", check.problem)
    }

    @Test
    fun oneLongWordIsNotEnough() {
        val check = VisitFeedbackRules.check("Inconstitucionalissimamente")
        assertFalse(check.isValid)
        assertEquals("Use pelo menos 3 palavras para descrever a visita.", check.problem)
    }

    @Test
    fun repeatedLettersAreRejected() {
        assertFalse(VisitFeedbackRules.check("aaaaaaaaaaaaaaaaaaaa").isValid)
        val check = VisitFeedbackRules.check("aaaa aaaa aaaa aaaa aaaa")
        assertFalse(check.isValid)
        assertEquals("Descreva a visita sem repetir a mesma letra.", check.problem)
    }

    @Test
    fun accentsAndNumbersCount() {
        assertTrue(VisitFeedbackRules.check("Não atendeu, loja fechada às 18h").isValid)
    }

    @Test
    fun emptyTextAsksForEverything() {
        assertEquals(
            "Escreva pelo menos 20 letras ou números (faltam 20).",
            VisitFeedbackRules.check("   ").problem
        )
    }
}
