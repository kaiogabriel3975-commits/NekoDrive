package com.nekodrive.app

import org.junit.Assert.*
import org.junit.Test

class TelaBloqueadaTest {
    @Test fun bloqueioComESemPip() {
        assertTrue(deveContinuarAudio(bloqueada = true, pip = false, reproduzir = true, indisponivel = false))
        assertTrue(deveContinuarAudio(true, true, true, false))
        assertTrue(deveContinuarAudio(false, true, true, false))
    }

    @Test fun naoReiniciaPausaNemTocaAoSairSemPip() {
        for (pip in listOf(true, false)) {
            assertFalse(deveContinuarAudio(true, pip, false, false))
            assertFalse(deveContinuarAudio(true, pip, true, true))
        }
        assertFalse(deveContinuarAudio(false, false, true, false))
    }
}
