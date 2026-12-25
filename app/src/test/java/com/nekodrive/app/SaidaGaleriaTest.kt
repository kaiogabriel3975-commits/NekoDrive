package com.nekodrive.app

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.ui.geometry.Offset
import com.nekodrive.app.ui.galeria.SaidaGaleria
import com.nekodrive.app.ui.galeria.midiaCompartilhada
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class SaidaGaleriaTest {
    private val origem = Offset(0.037f, 0.085f)
    private val velocidade = Offset(0.18f, 0.32f)
    private val impulso = Offset(0.34f, 0.67f)

    @Test fun deslizeInterrompeAberturaSemAnimarOutrasMiniaturas() {
        assertEquals("a", midiaCompartilhada("a", "a", true, false, false, null))
        assertNull(midiaCompartilhada("a", "a", true, true, false, null))
        assertNull(midiaCompartilhada("a", "b", true, false, false, null))
        assertNull(midiaCompartilhada("a", "a", true, false, true, null))
        assertNull(midiaCompartilhada("a", "c", false, true, true, null))
        assertEquals("c", midiaCompartilhada("a", "c", false, false, true, null))
    }

    @Test fun fecharDuranteInerciaUsaAImagemVisivelMesmoAntesDoRepouso() {
        assertEquals("c", midiaCompartilhada("a", "b", true, true, true, "c"))
        assertEquals("c", midiaCompartilhada("a", "d", false, false, true, "c"))
    }

    @Test fun mantemPoseEnquantoAguardaMiniatura() {
        for (abertura in listOf(0.15f, 0.5f, 1f)) {
            val saida = SaidaGaleria(origem, velocidade, impulso, 320f, abertura)
            val r = saida.restante(abertura)
            assertEquals(1f, r, 0f)
            assertEquals(origem, saida.deslocamento(r))
            for (destino in listOf(-1f, 0f, 1f)) {
                for (angulo in listOf(-0.64f, 0.71f)) {
                    assertEquals(angulo, saida.inclinacao(angulo, angulo, destino, r), 0f)
                    assertEquals(0f, saida.inclinacao(0f, angulo, destino, 0f), 0f)
                }
            }
            assertEquals(Offset.Zero, saida.deslocamento(saida.restante(0f)))
        }
    }

    @Test fun deslocamentoNaoRecebeDuasMolas() {
        val saida = SaidaGaleria(origem, Offset.Zero, Offset.Zero, 320f, 1f)
        val mola = FloatSpringSpec(0.95f, 320f, 0.001f)
        val r = mola.getValueFromNanos(100_000_000L, 1f, 0f, 0f)
        val p = saida.deslocamento(r)
        assertEquals(0.45f, p.x / origem.x, 0.002f)
        assertEquals(r, p.y / origem.y, 0.00001f)
        val x = saida.inclinacao(p.x * 16f, origem.x * 16f, -1f, r)
        assertTrue(x > 0f)
    }

    @Test fun preservaVelocidadeVisualNaSoltura() {
        for (k in listOf(320f, 370f, 420f)) {
            val mola = FloatSpringSpec(0.95f, k, 0.001f)
            val saida = SaidaGaleria(origem, velocidade, impulso, k, 1f)
            val dt = 0.001f
            val r = mola.getValueFromNanos(1_000_000L, 1f, 0f, 0f)
            val v = (saida.deslocamento(r) - origem) / dt
            assertEquals(velocidade.x, v.x, 0.02f)
            assertEquals(velocidade.y, v.y, 0.03f)
        }
    }

    @Test fun chegaAoDestinoEmAmbasAsDirecoes() {
        for (sinal in listOf(-1f, 1f)) for (hz in listOf(60, 90, 120)) {
            val saida = SaidaGaleria(origem * sinal, velocidade * sinal, impulso * sinal, 320f, 1f)
            val mola = FloatSpringSpec(0.95f, 320f, 0.001f)
            val fim = mola.getDurationNanos(1f, 0f, 0f)
            for (t in 0L..fim step (1_000_000_000L / hz)) {
                val r = saida.restante(mola.getValueFromNanos(t, 1f, 0f, 0f))
                val x = saida.deslocamento(r).x
                assertTrue(x * sinal >= 0f && abs(x) < 0.06f)
                assertTrue(saida.inclinacao(x * 16f, sinal * origem.x * 16f, -sinal, r) * sinal >= 0f)
            }
            assertEquals(Offset.Zero, saida.deslocamento(0f))
        }
    }
}
