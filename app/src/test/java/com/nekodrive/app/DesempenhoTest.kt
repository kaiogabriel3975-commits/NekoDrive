package com.nekodrive.app

import com.nekodrive.app.data.FilaDownloads
import com.nekodrive.app.data.Limite
import com.nekodrive.app.ui.*
import com.nekodrive.app.ui.galeria.Qualidade
import com.nekodrive.app.ui.galeria.escolherFonteReal
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class DesempenhoTest {
    @Test fun automaticoPorPadraoEPerfisManuais() {
        val p = PreferenciaVisual()
        assertEquals(Perfil.AUTOMATICO, p.perfil)
        assertEquals(QualidadeVisual.alta, p.resolver(2, 0, false))
        assertEquals(QualidadeVisual.equilibrada, p.resolver(2, 1, false))
        assertEquals(QualidadeVisual.economica, p.resolver(2, 0, true))
        assertEquals(QualidadeVisual.economica, p.resolver(0, 2, false))
        assertEquals(QualidadeVisual.alta, p.copy(perfil = Perfil.ALTA).resolver(0, 2, true))
        val manual = PreferenciaVisual(Perfil.PERSONALIZADO, 75, 15, 0, 1)
        assertEquals(QualidadeVisual(75, 15, 0, 1, 2400), manual.resolver(1, 1, false))
    }

    @Test fun evitaOscilacoesERecuperaAosPoucos() {
        val a = AvaliadorQuadros(2)
        repeat(120) { a.registrar(100, 0) }
        repeat(119) { a.registrar(20, 16) }
        assertEquals(0, a.penalidade)
        assertTrue(a.registrar(20, 16))
        assertEquals(1, a.penalidade)
        repeat(300) { a.registrar(20, 16) }
        assertEquals(2, a.penalidade)
        repeat(299) { a.registrar(6, 8) }
        assertEquals(2, a.penalidade)
        repeat(301) { a.registrar(6, 8) }
        assertEquals(0, a.penalidade)
    }

    @Test fun gifGrandeOuSemTamanhoNaoBaixaNaGrade() {
        assertFalse(permiteGifOriginal(null))
        assertFalse(permiteGifOriginal(0))
        assertTrue(permiteGifOriginal(2097152))
        assertFalse(permiteGifOriginal(2097153))
    }

    @Test fun qualidadeAutomaticaEscolheFluxoReal() {
        val original = Qualidade("4K", 2160, null, true)
        val hd = Qualidade("HD", 720, "hd", false)
        val reduzida = Qualidade("540p", 540, "hd", false, 540, 720)
        val sd = Qualidade("SD", 360, "sd", false)
        val opcoes = listOf(original, hd, reduzida, sd)
        assertSame(sd, escolherFonteReal(opcoes, 540))
        assertSame(hd, escolherFonteReal(opcoes, 1080))
        assertSame(original, escolherFonteReal(listOf(original), 540))
        assertNull(escolherFonteReal(emptyList(), 720))
    }

    @Test fun filaMantemDoisAtivosRespeitaCancelamentoEDeduplica() = runBlocking {
        val fila = FilaDownloads(this)
        val liberar = CompletableDeferred<Unit>()
        val executados = mutableListOf<Int>()
        var finalizados = 0
        repeat(1000) { i ->
            fila.adicionar("a|$i", { finalizados++ }) {
                executados.add(i)
                liberar.await()
            }
        }
        yield()
        assertEquals(listOf(0, 1), executados)
        assertEquals(2, coroutineContext.job.children.count())
        fila.adicionar("a|2", { fail() }) { fail() }
        fila.cancelar("a|2")
        fila.cancelar("a|1")
        liberar.complete(Unit)
        withTimeout(5000) { while (finalizados < 1000) yield() }
        assertEquals(999, executados.size)
        assertFalse(2 in executados)
        assertFalse(fila.contem("a|999"))
    }

    @Test fun reduzirLimiteNaoCancelaAtivosENaoPerdeVagas() = runBlocking {
        val limite = Limite(2)
        val a = CompletableDeferred<Unit>()
        val b = CompletableDeferred<Unit>()
        val primeiro = launch { limite.executar { a.await() } }
        val segundo = launch { limite.executar { b.await() } }
        yield()
        limite.ajustar(1)
        var iniciou = false
        val terceiro = launch { limite.executar { iniciou = true } }
        a.complete(Unit)
        primeiro.join()
        yield()
        assertFalse(iniciou)
        segundo.cancelAndJoin()
        withTimeout(2000) { terceiro.join() }
        assertTrue(iniciou)
        assertTrue(b.isActive)
    }
}
