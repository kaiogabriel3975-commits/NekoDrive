package com.nekodrive.app

import com.nekodrive.app.ui.QualidadeVisual
import com.nekodrive.app.ui.galeria.raioPreviaDp
import org.junit.Assert.*
import org.junit.Test

class AnimacoesLevesTest {
    @Test fun preservaPerfilEAlteraSomenteReflexos() {
        for (fps in listOf(10, 15, 20, 30, 45, 60)) {
            val perfil = QualidadeVisual.alta.copy(reflexosFps = fps)
            assertEquals(perfil.copy(reflexosFps = minOf(fps, 20)), perfil.paraAnimacoes(true))
            assertSame(perfil, perfil.paraAnimacoes(false))
            assertEquals(fps, perfil.reflexosFps)
        }
    }

    @Test fun previaNitidaNoCardEDesfocadaAoAmpliar() {
        for (leve in listOf(false, true)) {
            val limite = if (leve) 2.5f else 5f
            assertEquals(0f, raioPreviaDp(300f, 0, leve), 0f)
            assertEquals(0f, raioPreviaDp(540f, 1080, leve), 0f)
            assertEquals(limite / 2, raioPreviaDp(725f, 1000, leve), 0.001f)
            assertEquals(limite, raioPreviaDp(1080f, 1080, leve), 0f)
            assertEquals(limite, raioPreviaDp(2400f, 1080, leve), 0f)
            val raios = (0..1200 step 10).map { raioPreviaDp(it.toFloat(), 1000, leve) }
            assertTrue(raios.zipWithNext().all { (a, b) -> a <= b })
        }
    }
}
