package com.nekodrive.app

import androidx.activity.BackEventCompat
import com.nekodrive.app.ui.conduzirVolta
import com.nekodrive.app.ui.drive.revelarCapa
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class VoltarTest {
    private fun evento(progresso: Float, borda: Int = BackEventCompat.EDGE_LEFT) =
        BackEventCompat(0f, 0f, progresso, borda)

    @Test fun cancelarNaoAlteraAPilha() = runBlocking {
        val pilha = mutableListOf("raiz", "pasta")
        var progresso = 0f
        val eventos = flow {
            emit(evento(0.5f))
            assertEquals(0.5f, progresso, 0f)
            emit(evento(0.2f))
            assertEquals(0.2f, progresso, 0f)
            throw CancellationException()
        }
        conduzirVolta(true, { p, _ -> progresso = p }, { progresso = 0f }, { pilha.removeAt(1) }, eventos::collect)
        assertEquals(0f, progresso, 0f)
        assertEquals(2, pilha.size)
    }

    @Test fun confirmarUmaVezPorGestoEmCadaBorda() = runBlocking {
        var quantidade = 0
        val posicoes = mutableListOf<Float>()
        for (lado in listOf(BackEventCompat.EDGE_LEFT, BackEventCompat.EDGE_RIGHT)) {
            val eventos = flowOf(evento(0f, lado), evento(0.8f, lado))
            conduzirVolta(true, { p, sentido -> if (p > 0f) posicoes.add(p * sentido) },
                { fail() }, { quantidade++ }, eventos::collect)
        }
        assertEquals(2, quantidade)
        assertEquals(listOf(0.8f, -0.8f), posicoes)
    }

    @Test fun botaoEAnimacoesDesligadas() = runBlocking {
        var voltas = 0
        conduzirVolta(true, { _, _ -> fail() }, { fail() }, { voltas++ }, emptyFlow<BackEventCompat>()::collect)
        conduzirVolta(false, { _, _ -> fail() }, { fail() }, { voltas++ }, flowOf(evento(0.6f))::collect)
        assertEquals(2, voltas)
    }

    @Test fun capaSoApareceQuandoAPastaRecuou() {
        for ((w, h) in listOf(1080 to 2400, 2400 to 1080)) {
            assertEquals(0f, revelarCapa(w.toFloat(), h.toFloat(), w, h), 0f)
            assertEquals(0f, revelarCapa(w * 0.8f, h * 0.8f, w, h), 0f)
            assertEquals(0.5f, revelarCapa(w * 0.68f, h * 0.68f, w, h), 0.001f)
            assertEquals(1f, revelarCapa(420f, 460f, w, h), 0f)
            assertEquals(1f, revelarCapa(56f, 56f, w, h), 0f)
        }
    }
}
