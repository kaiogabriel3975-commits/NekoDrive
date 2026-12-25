package com.nekodrive.app

import com.nekodrive.app.ui.galeria.FisicaGaleria
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class FisicaGaleriaTest {
    private val fisica = FisicaGaleria

    @Test fun resistenciaProgressiva() {
        assertEquals(0f, fisica.vertical(-0.1f), 0f)
        for ((dedo, midia) in listOf(0.05f to 0.02f, 0.15f to 0.05f, 0.30f to 0.08f, 0.50f to 0.10f)) {
            assertEquals(midia, fisica.vertical(dedo), 0.005f)
        }
        var incremento = 1f
        for (i in 1..100) {
            val y = fisica.vertical(i / 100f)
            val delta = y - fisica.vertical((i - 1) / 100f)
            assertTrue(y <= fisica.LIMITE && delta in 0f..incremento)
            incremento = delta
        }
    }

    @Test fun gestoHorizontalSoNaoDeslocaNemFecha() {
        assertEquals(0f, fisica.lateral(1f, 0f), 0f)
        assertFalse(fisica.fechar(0f, 4f, 1920f))
        assertFalse(fisica.fechar(0.10f, 0f, 1920f))
        assertTrue(fisica.fechar(0.18f, 0f, 1920f))
        assertTrue(fisica.fechar(0.05f, 2f, 1920f))
        assertFalse(fisica.fechar(0.05f, -2f, 1920f))
    }

    @Test fun impulsoLimitadoEPerspectivaSimetrica() {
        assertEquals(0f, fisica.impulsoY(0f, 0f), 0f)
        assertTrue(fisica.impulsoY(0.6f, 1f) < fisica.impulsoY(0.1f, 1f))
        assertTrue(fisica.impulsoY(0f, 100f) <= 1.2f)
        assertTrue(abs(fisica.lateral(10f, 1f)) <= 0.055f)
        assertEquals(-fisica.lateral(-0.3f, 0.7f), fisica.lateral(0.3f, 0.7f), 0f)
        for (p in listOf(-0.1f, 0f, 1f, 1.1f)) assertEquals(0f, fisica.arco(p), 0f)
        assertEquals(1f, fisica.arco(0.5f), 0f)
    }
}
