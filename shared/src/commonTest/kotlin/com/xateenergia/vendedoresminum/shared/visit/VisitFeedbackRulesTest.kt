package com.xateenergia.vendedoresminum.shared.visit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
        assertEquals(3, check.missingCharacters)
        assertEquals("Faltam 3 caracteres", check.problem)
    }

    @Test
    fun oneLongWordIsNotEnough() {
        val check = VisitFeedbackRules.check("Inconstitucionalissimamente")
        assertFalse(check.isValid)
        assertEquals("Escreva pelo menos 3 palavras", check.problem)
    }

    @Test
    fun repeatedLettersAreRejected() {
        assertFalse(VisitFeedbackRules.check("aaaaaaaaaaaaaaaaaaaa").isValid)
        val check = VisitFeedbackRules.check("aaaa aaaa aaaa aaaa aaaa")
        assertFalse(check.isValid)
        assertEquals("Use palavras variadas", check.problem)
    }

    @Test
    fun fourDistinctCharactersAreNotEnoughButFiveAre() {
        // 3 palavras, 16 letras, so 4 letras diferentes (a, b, c, d).
        assertEquals("Use palavras variadas", VisitFeedbackRules.check("abcd abcd abcd abcd").problem)
        // Com uma letra diferente a mais, vale.
        assertTrue(VisitFeedbackRules.check("abcd abcd abcd abce").isValid)
    }

    @Test
    fun twoWordsAreNotEnoughAndOneLetterWordsDoNotCount() {
        assertEquals("Escreva pelo menos 3 palavras", VisitFeedbackRules.check("Atendimento realizado").problem)
        assertEquals("Escreva pelo menos 3 palavras", VisitFeedbackRules.check("Atendimento e realizado").problem)
        assertTrue(VisitFeedbackRules.check("Atendimento foi realizado").isValid)
    }

    @Test
    fun accentsAndNumbersCount() {
        assertTrue(VisitFeedbackRules.check("Não atendeu, loja fechada às 18h").isValid)
    }

    @Test
    fun emptyTextAsksForEverything() {
        assertEquals("Faltam 15 caracteres", VisitFeedbackRules.check("   ").problem)
    }

    @Test
    fun fifteenLettersIsTheMinimum() {
        // 5 + 6 + 4 = 15 letras.
        assertTrue(VisitFeedbackRules.check("Lojas fechou cedo").isValid)
        // 4 + 6 + 4 = 14 letras.
        val oneShort = VisitFeedbackRules.check("Loja fechou cedo")
        assertEquals(1, oneShort.missingCharacters)
        assertEquals("Falta 1 caractere", oneShort.problem)
    }
}
