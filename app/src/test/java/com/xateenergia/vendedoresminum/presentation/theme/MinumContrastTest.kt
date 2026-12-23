package com.xateenergia.vendedoresminum.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonVariant
import com.xateenergia.vendedoresminum.presentation.components.colors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Paleta do manual e contraste minimo de texto (WCAG AA, 4,5:1). */
class MinumContrastTest {
    @Test
    fun paleta_segue_o_manual() {
        assertEquals(Color(0xFF00463A), MinumColors.Dark)
        assertEquals(Color(0xFF009279), MinumColors.Primary)
        assertEquals(Color(0xFF00D2AE), MinumColors.Accent)
        assertEquals(Color(0xFFA4E0CE), MinumColors.Mint)
        assertEquals(Color(0xFFF2F4FA), MinumColors.Page)
        assertEquals(Color(0xFF5889FB), MinumColors.Link)
        assertEquals(Color(0xFFFDF083), MinumColors.MapTarget)
    }

    @Test
    fun botoes_tem_texto_legivel() {
        MinumButtonVariant.entries.forEach { variant ->
            val colors = variant.colors()
            assertReadable("botao $variant", colors.content, colors.container)
        }
        assertReadable("check-out liberado", MinumColors.Dark, MinumColors.Accent)
    }

    @Test
    fun textos_e_status_sao_legiveis() {
        listOf(MinumColors.Surface, MinumColors.Page).forEach { background ->
            assertReadable("acao em texto", MinumColors.SecondaryContent, background)
            assertReadable("texto", MinumColors.Text, background)
            assertReadable("texto de apoio", MinumColors.TextSecondary, background)
        }
        assertReadable("aviso do mapa", MinumColors.OnDark, MinumColors.Dark)
        MinumTone.entries.forEach { assertReadable("status $it", it.colors.content, it.colors.container) }
        MinumCalloutTone.entries.forEach { assertReadable("aviso $it", it.content, it.container) }
        MinumValueTone.entries.forEach { assertReadable("valor $it", it.color, MinumColors.Surface) }
    }

    private fun assertReadable(name: String, text: Color, background: Color) {
        val ratio = contrast(text, background)
        assertTrue("$name: contraste $ratio, minimo 4.5", ratio >= 4.5f)
    }

    private fun contrast(first: Color, second: Color): Float {
        val a = first.luminance()
        val b = second.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }
}
