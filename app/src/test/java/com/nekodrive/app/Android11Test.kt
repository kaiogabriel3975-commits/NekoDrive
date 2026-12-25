package com.nekodrive.app

import com.nekodrive.app.ui.prazoPorFrequencia
import com.nekodrive.app.ui.tamanhoReduzido
import org.junit.Assert.assertEquals
import org.junit.Test

class Android11Test {
    @Test fun prazoDeQuadroSemDeadline() {
        assertEquals(16_666_666L, prazoPorFrequencia(60f))
        assertEquals(11_111_111L, prazoPorFrequencia(90f))
        assertEquals(8_333_333L, prazoPorFrequencia(120f))
        for (hz in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY))
            assertEquals(prazoPorFrequencia(60f), prazoPorFrequencia(hz))
    }

    @Test fun camadasCobremOBordoSemTexturaVazia() {
        assertEquals(1, tamanhoReduzido(0f, 16f))
        assertEquals(1, tamanhoReduzido(0.1f, 16f))
        assertEquals(68, tamanhoReduzido(1080f, 16f))
        assertEquals(150, tamanhoReduzido(2400f, 16f))
    }
}
