package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Export con formato Revolico (v1.9): el título tiene menos de 80
 * caracteres y la descripción menos de 1.000, con precio solo en USD
 * y la línea de WhatsApp para pagar en MN siempre presente, aunque
 * el texto generado sea muy largo.
 */
class RevolicoExportTest {

    private val config = MarketConfig()

    private fun bluettiPost(
        hook: String = "🔥 BLUETTI AC180 — Respaldo eléctrico ante apagones",
        body: String = "Respaldo eléctrico ante apagones.\n\nBLUETTI AC180 en TiendaMax.org, \$620 USD.\n1152Wh • 1800W • Carga solar.\n\nDisponible hoy en La Habana.",
        headline: String = "Respaldo eléctrico ante apagones",
        productName: String = "BLUETTI AC180",
        price: Double = 620.0
    ) = ScheduledPost(
        productName = productName,
        productPrice = price,
        solutionHeadline = headline,
        hook = hook,
        body = body,
        cta = "Escríbeme por WhatsApp para pedirlo: https://wa.me/5354320170"
    )

    @Test
    fun revolicoTitle_isUnder80Chars() {
        val post = bluettiPost()
        val title = post.revolicoTitle()
        assertTrue("Título: $title", title.length < 80)
        assertEquals("BLUETTI AC180 — Respaldo eléctrico ante apagones", title)
    }

    @Test
    fun revolicoTitle_truncatesLongNamesCleanly() {
        val post = bluettiPost(
            productName = "Batería Automotriz Lubrim 75Ah 12V de ciclo profundo para respaldo solar",
            headline = "Respaldo eléctrico ante apagones y energía propia en casa"
        )
        val title = post.revolicoTitle()
        assertTrue("Título: $title", title.length < 80)
        assertTrue("Título: $title", title.endsWith("…"))
        assertFalse("Título: $title", title.contains("  "))
    }

    @Test
    fun revolicoDescription_exampleIsUnder1000Chars_usdOnly_whatsappPresent() {
        val post = bluettiPost()
        val description = post.revolicoDescription(config)
        assertTrue("Descripción: ${description.length} chars", description.length < 1000)
        assertTrue(description.contains("Precio: \$620 USD"))
        assertTrue(description.contains("https://wa.me/5354320170"))
        assertTrue(description.contains("Respaldo eléctrico ante apagones"))
        assertFalse("La descripción no debe llevar precios en CUP", description.contains("CUP"))
        assertFalse("La descripción no debe llevar comisiones", description.contains("comis"))
    }

    @Test
    fun revolicoDescription_veryLongBody_staysUnder1000AndKeepsWhatsapp() {
        val longBody = "Respaldo eléctrico ante apagones. " +
            "Capacidad 1152Wh. Potencia 1800W. Salida AC de onda pura. ".repeat(25)
        val post = bluettiPost(body = longBody)
        val description = post.revolicoDescription(config)
        assertTrue("Descripción: ${description.length} chars", description.length < 1000)
        assertTrue(description.contains("Precio: \$620 USD"))
        assertTrue(description.endsWith("https://wa.me/5354320170"))
        assertTrue(description.contains("…"))
    }

    @Test
    fun revolicoDescription_emptyHookAndBody_fallsBackToHeadline() {
        val post = bluettiPost(hook = "", body = "")
        val description = post.revolicoDescription(config)
        assertTrue("Descripción: ${description.length} chars", description.length < 1000)
        assertTrue(description.contains("Respaldo eléctrico ante apagones"))
        assertTrue(description.contains("https://wa.me/5354320170"))
    }

    @Test
    fun formattedCopyForRevolico_titleFirstThenDescription() {
        val post = bluettiPost()
        val copy = post.formattedCopyFor(PostFormat.REVOLICO, config)
        val lines = copy.lines()
        assertEquals("BLUETTI AC180 — Respaldo eléctrico ante apagones", lines.first())
        assertTrue(copy.contains("Precio: \$620 USD"))
        assertTrue(copy.contains("https://wa.me/5354320170"))
    }

    @Test
    fun truncateClean_doesNotCutMidWord() {
        assertEquals("aaa…", truncateClean("aaa bbb ccc ddd", 8))
        assertEquals("hola", truncateClean("hola", 10))
        assertEquals("sinespaciosl…", truncateClean("sinespacioslargapalabra", 13))
    }
}
