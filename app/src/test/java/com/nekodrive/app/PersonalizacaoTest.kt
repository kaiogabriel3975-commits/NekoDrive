package com.nekodrive.app

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.nekodrive.app.ui.Velocidade
import com.nekodrive.app.ui.theme.paletas
import com.nekodrive.app.ui.theme.esquema
import org.junit.Assert.*
import org.junit.Test

class PersonalizacaoTest {
    @Test fun contrasteDosTemas() {
        assertEquals(7, paletas.map { it.id }.distinct().size)
        for (paleta in paletas) for (escuro in listOf(false, true)) {
            val cores = paleta.esquema(escuro)
            fun contraste(a: Color, b: Color) {
                val l1 = a.luminance() + 0.05f
                val l2 = b.luminance() + 0.05f
                assertTrue(paleta.nome, maxOf(l1, l2) / minOf(l1, l2) >= 4.5f)
            }
            contraste(cores.primary, cores.surface)
            contraste(cores.primary, cores.onPrimary)
            contraste(cores.secondaryContainer, cores.onSecondaryContainer)
            contraste(cores.onSurfaceVariant, cores.surfaceVariant)
            contraste(cores.onBackground, cores.background)
        }
    }

    @Test fun velocidadeEDuracaoDasMolas() {
        try {
            Velocidade.definir(Velocidade.NORMAL)
            assertEquals(300, Velocidade.tempo(300))
            assertEquals(320f, Velocidade.rigidez(320f), 0f)
            for (i in Velocidade.MIN..Velocidade.MAX) {
                Velocidade.definir(i)
                val mola = FloatSpringSpec(0.95f, Velocidade.rigidez(320f), 0.001f)
                val tempo = mola.getDurationNanos(0f, 1f, 0f) / 1_000_000f
                assertEquals(Velocidade.tempo(474).toFloat(), tempo, 3f)
            }
            Velocidade.definir(0)
            assertEquals(600, Velocidade.tempo(300))
            Velocidade.definir(100)
            assertEquals(200, Velocidade.tempo(300))
        } finally {
            Velocidade.definir(Velocidade.NORMAL)
        }
    }
}
