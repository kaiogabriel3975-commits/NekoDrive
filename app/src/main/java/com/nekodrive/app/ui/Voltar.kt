package com.nekodrive.app.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.core.rememberTransition
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** O evento tradicional termina o fluxo sem emitir progresso. Cancelar nunca executa a ação. */
@Composable
internal fun Voltar(
    ativo: Boolean,
    mover: suspend (Float, Float) -> Unit,
    cancelar: () -> Unit,
    confirmar: () -> Unit,
) {
    PredictiveBackHandler(enabled = ativo) { eventos ->
        conduzirVolta(!Animacoes.sem, mover, cancelar, confirmar) { eventos.collect(it) }
    }
}

internal suspend fun conduzirVolta(
    animar: Boolean,
    mover: suspend (Float, Float) -> Unit,
    cancelar: () -> Unit,
    confirmar: () -> Unit,
    coletar: suspend (FlowCollector<BackEventCompat>) -> Unit,
) {
    try {
        coletar { e ->
            if (animar) mover(e.progress.coerceIn(0f, 1f), if (e.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f)
        }
    } catch (e: CancellationException) {
        cancelar()
        return
    }
    confirmar()
}

private class Retorno { var tarefa: Job? = null }

/** A pilha continua intocada até a confirmação. A prévia e a conclusão usam a mesma transição. */
@Composable
internal fun <T : Any> navegacaoPreditiva(
    atual: T,
    anterior: T?,
    ativo: Boolean,
    limite: Float,
    confirmar: () -> Unit,
): Transition<T> {
    val estado = remember { SeekableTransitionState(atual) }
    val navegacao = rememberTransition(estado, label = "navegacao")
    val escopo = rememberCoroutineScope()
    val retorno = remember { Retorno() }
    val vigente by rememberUpdatedState(atual)
    LaunchedEffect(atual) {
        retorno.tarefa?.cancel()
        if (Animacoes.sem) estado.snapTo(atual) else estado.animateTo(atual)
    }
    Voltar(
        ativo = ativo && anterior != null,
        mover = { p, _ ->
            retorno.tarefa?.cancel()
            if (anterior != null && vigente == atual && estado.currentState == atual) {
                estado.seekTo(p * limite, anterior)
            }
        },
        cancelar = {
            retorno.tarefa?.cancel()
            retorno.tarefa = escopo.launch {
                if (vigente == atual && estado.currentState == atual && estado.targetState == anterior) {
                    val inicial = estado.fraction
                    val duracao = Velocidade.tempo(160) * 1_000_000f
                    val inicio = withFrameNanos { it }
                    while (inicial > 0f && vigente == atual) {
                        val t = (withFrameNanos { it } - inicio) / duracao
                        if (t >= 1f) break
                        estado.seekTo(inicial * (1f - t) * (1f - t), estado.targetState)
                    }
                    if (vigente == atual) estado.snapTo(atual)
                }
            }
        },
        confirmar = { if (vigente == atual) confirmar() },
    )
    return navegacao
}

internal class PreviaVolta {
    val progresso = Animatable(0f)
    var lado by mutableFloatStateOf(1f)

    @Composable
    fun observar(ativo: Boolean, confirmar: () -> Unit) {
        val escopo = rememberCoroutineScope()
        fun retornar() {
            escopo.launch { progresso.animateTo(0f, Animacoes.espec(mola(1f, 500f), transicao(110))) }
        }
        Voltar(ativo, { p, sentido ->
            lado = sentido
            progresso.snapTo(p)
        }, ::retornar) {
            confirmar()
            retornar()
        }
    }

    fun aplicar(modifier: Modifier): Modifier = modifier.graphicsLayer {
        val p = progresso.value.coerceIn(0f, 1f)
        scaleX = 1f - 0.12f * p
        scaleY = scaleX
        translationX = lado * 18f * density * p
        alpha = 1f - 0.55f * p
    }
}

/** O handler fica dentro da janela, para que o gesto não feche a tela atrás do diálogo. */
@Composable
internal fun DialogoPreditivo(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    aoVoltar: () -> Unit = onDismissRequest,
) {
    val previa = remember { PreviaVolta() }
    AlertDialog(
        modifier = previa.aplicar(Modifier),
        onDismissRequest = onDismissRequest,
        title = {
            previa.observar(true, aoVoltar)
            title()
        },
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}
