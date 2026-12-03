package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Radar local (v1.10): el análisis de La Habana armado en el teléfono,
 * sin IA y sin Firebase. Verifica que las recomendaciones usan solo
 * productId reales con stock, que la energía va primero y que no hay
 * límite de caracteres (el truncado de Revolico no aplica aquí).
 */
class HavanaRadarLocalTest {

    private fun product(
        id: Long,
        nombre: String,
        categoria: String,
        subcategoria: String = "",
        stock: Int = 5,
        masVendido: Boolean = false,
        digital: Boolean = false,
        precioActual: Double = 100.0
    ) = TiendaMaxProduct(
        id = id,
        nombre = nombre,
        categoria = categoria,
        subcategoria = subcategoria,
        stock = stock,
        masVendido = masVendido,
        digital = digital,
        precioActual = precioActual
    )

    private fun testCatalog() = listOf(
        product(1, "BLUETTI AC180", "Energía", "Estaciones de energía", stock = 8, masVendido = true, precioActual = 620.0),
        product(2, "Batería LiFePO4 POERUNI 12.8V 100Ah", "Energía", "Baterías", stock = 7, precioActual = 210.0),
        product(3, "Inversor de corriente 1000W", "Energía", "Inversores", stock = 4, precioActual = 90.0),
        product(4, "Ventilador recargable 12 pulgadas", "Hogar", "Ventiladores", stock = 10, precioActual = 35.0),
        product(5, "Samsung Galaxy A16 4/128", "Teléfonos", "Celulares", stock = 3, precioActual = 80.0),
        product(6, "Olla arrocera eléctrica", "Hogar", "Cocina", stock = 6, precioActual = 25.0),
        product(7, "Cable de red Cat6A por metros", "Conectividad", "Cables", stock = 0, precioActual = 280.0),
        product(8, "Tarjeta regalo digital", "Tarjetas", "Digitales", stock = 99, digital = true, precioActual = 20.0),
        product(9, "Aceite Mannol 5W-30 5L", "Lubricantes", "Aceites de motor", stock = 12, precioActual = 40.0),
        product(10, "Manillas de freno para moto", "Motos", "Repuestos", stock = 9, precioActual = 40.0)
    )

    @Test
    fun localAnalysis_returnsExactlyFourRecommendations() {
        val analysis = buildLocalHavanaAnalysis(testCatalog())
        assertEquals(4, analysis.recommendations.size)
    }

    @Test
    fun localAnalysis_allIdsExistAndHaveStock() {
        val catalog = testCatalog()
        val byId = catalog.associateBy { it.id }
        val analysis = buildLocalHavanaAnalysis(catalog)
        assertTrue(analysis.recommendations.isNotEmpty())
        for (rec in analysis.recommendations) {
            val found = byId[rec.productId]
            assertTrue("ID inventado: ${rec.productId}", found != null)
            assertTrue("Sin stock: ${rec.productId}", found!!.stock > 0)
            assertFalse("Tarjeta digital no disponible: ${rec.productId}", found.digital)
        }
        val ids = analysis.recommendations.map { it.productId }.toSet()
        assertFalse("Agotado recomendado", 7L in ids)
        assertFalse("Digital recomendado", 8L in ids)
    }

    @Test
    fun localAnalysis_titlesAreNotEmpty() {
        val analysis = buildLocalHavanaAnalysis(testCatalog())
        assertTrue(analysis.topNeedLabel.isNotBlank())
        assertTrue(analysis.pulseHeadline.isNotBlank())
        assertTrue(analysis.havanaInsight.isNotBlank())
        for (rec in analysis.recommendations) {
            assertTrue("Título vacío", rec.solutionTitle.isNotBlank())
            assertTrue("Problema vacío", rec.problemSolved.isNotBlank())
            assertTrue("Motivo vacío", rec.whyHavanaNeedsIt.isNotBlank())
            assertTrue("Hora vacía", rec.suggestedTime.isNotBlank())
        }
    }

    @Test
    fun localAnalysis_energyFirstAndUrgencyDescending() {
        val analysis = buildLocalHavanaAnalysis(testCatalog())
        val recs = analysis.recommendations
        assertEquals(1L, recs.first().productId)
        assertTrue("La energía debe ir primero", recs.first().urgencyScore >= 95)
        for (i in 0 until recs.size - 1) {
            assertTrue(
                "Urgencia debe bajar: ${recs[i].urgencyScore} < ${recs[i + 1].urgencyScore}",
                recs[i].urgencyScore >= recs[i + 1].urgencyScore
            )
        }
    }

    @Test
    fun localAnalysis_recentProductsDeprioritized() {
        val analysis = buildLocalHavanaAnalysis(testCatalog(), recentProductIds = setOf(1L))
        // El BLUETTI es el más vendido, pero al ser reciente baja; el POERUNI sube.
        assertEquals(2L, analysis.recommendations.first().productId)
    }

    @Test
    fun localAnalysis_emptyCatalogThrowsCleanly() {
        assertThrows(IllegalStateException::class.java) {
            buildLocalHavanaAnalysis(emptyList())
        }
        assertThrows(IllegalStateException::class.java) {
            buildLocalHavanaAnalysis(
                listOf(product(7, "Cable de red Cat6A por metros", "Conectividad", "Cables", stock = 0))
            )
        }
    }

    @Test
    fun localAnalysis_fewerThanFourReturnsWhatExists() {
        val analysis = buildLocalHavanaAnalysis(
            listOf(
                product(1, "BLUETTI AC180", "Energía", "Estaciones de energía", stock = 8),
                product(4, "Ventilador recargable 12 pulgadas", "Hogar", "Ventiladores", stock = 10)
            )
        )
        assertEquals(2, analysis.recommendations.size)
    }

    @Test
    fun localAnalysis_noCharacterLimitApplied() {
        // Dos productos de energía con nombres muy largos comparten ángulo:
        // el segundo título lleva el nombre completo, sin el corte a 79
        // caracteres del export de Revolico.
        val longNameA = "Batería Automotriz Lubrim 75Ah 12V de ciclo profundo para respaldo solar en el hogar cubano con garantía total"
        val longNameB = "Batería LiFePO4 POERUNI 12.8V 100Ah de litio para respaldo solar en el hogar cubano con garantía total"
        val analysis = buildLocalHavanaAnalysis(
            listOf(
                product(1, longNameA, "Energía", "Baterías", stock = 8),
                product(2, longNameB, "Energía", "Baterías", stock = 7)
            )
        )
        val titles = analysis.recommendations.map { it.solutionTitle }
        assertTrue("El nombre largo debe ir completo", titles.any { it.contains(longNameB) })
        assertTrue("Sin truncado de Revolico", titles.any { it.length > 79 })
    }

    @Test
    fun localAnalysis_motorOilIsNotMobility() {
        // "Aceite de motor" contiene "MOTO" como subcadena, pero no es
        // movilidad: con solo energía y aceite, el aceite va después.
        val analysis = buildLocalHavanaAnalysis(
            listOf(
                product(9, "Aceite Mannol 5W-30 5L", "Lubricantes", "Aceites de motor", stock = 12),
                product(1, "BLUETTI AC180", "Energía", "Estaciones de energía", stock = 8)
            )
        )
        assertEquals(1L, analysis.recommendations.first().productId)
        assertEquals("Solución práctica para el hogar en Cuba", analysis.recommendations[1].solutionTitle)
    }
}
