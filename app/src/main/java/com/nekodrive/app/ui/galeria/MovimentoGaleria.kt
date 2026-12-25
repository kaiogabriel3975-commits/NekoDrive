package com.nekodrive.app.ui.galeria

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import com.nekodrive.app.ui.mola
import com.nekodrive.app.ui.transicao
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.nekodrive.app.ui.Animacoes
import com.nekodrive.app.ui.Velocidade
import androidx.compose.animation.core.spring
import com.nekodrive.app.ui.drive.TempoGaleria
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Uma única posição elástica em duas dimensões, compartilhada pela foto, vídeo e controles. */
internal class MovimentoGaleria(
    private val scope: CoroutineScope,
    private val expansao: State<Float>,
) {
    private val posicao = Animatable(Offset.Zero, Offset.VectorConverter)
    private val precisao = Offset(0.0003f, 0.0003f)
    private var saida by mutableStateOf<SaidaGaleria?>(null)
    var largura = 1f
    var altura = 1f
    val rastreador = VelocityTracker()
    var lateral = 0f
    var pinca = false
    var distancia = 0f
        private set

    private val abertura get() = expansao.value.coerceIn(0f, 1f)
    private fun arrasto(p: Offset) = (p.y / FisicaGaleria.LIMITE).coerceIn(0f, 1f)
    private val arrasto get() = arrasto(saida?.origem ?: posicao.value)
    val fundo get() = abertura * (1f - 0.55f * arrasto)
    val controles get() = abertura * (1f - 1.45f * arrasto).coerceIn(0f, 1f)

    fun iniciar() { distancia = 0f }

    fun mover(delta: Float) {
        if (pinca || TempoGaleria.fechando) return
        distancia = (distancia + delta / altura).coerceIn(0f, 1f)
        val y = FisicaGaleria.vertical(distancia)
        val x = if (Animacoes.normais) FisicaGaleria.lateral(lateral / largura, y / FisicaGaleria.LIMITE) else 0f
        val alvo = Offset(x, y)
        // Animatable preserva a velocidade ao trocar o alvo, inclusive ao inverter o gesto.
        scope.launch {
            if (saida != null) return@launch
            when {
                Animacoes.sem -> posicao.snapTo(alvo)
                Animacoes.leves -> posicao.animateTo(alvo, spring(1f, 900f, precisao))
                else -> posicao.animateTo(alvo, spring(0.9f, 640f, precisao))
            }
        }
    }

    // A prévia usa a mesma camada que o arrasto. Ao confirmar, fechar() captura a pose atual.
    suspend fun preverVolta(progresso: Float, lado: Float) {
        if (saida != null) return
        distancia = 0f
        val x = if (Animacoes.normais) lado * 0.045f * progresso else 0f
        posicao.snapTo(Offset(x, 0.085f * progresso))
    }

    fun cancelar() {
        if (saida != null) return
        distancia = 0f
        scope.launch {
            posicao.animateTo(Offset.Zero, Animacoes.espec(mola(0.9f, 300f, precisao), transicao(120)))
        }
    }

    fun fechar(velocidade: Float, vx: Float) {
        if (saida != null) return
        val origem = posicao.value
        val tangente = posicao.velocity
        val impulso = Offset(
            (vx * 0.15f).coerceIn(-0.7f, 0.7f),
            FisicaGaleria.impulsoY(distancia, velocidade),
        )
        TempoGaleria.iniciarVolta(velocidade)
        saida = SaidaGaleria(
            origem,
            if (Animacoes.normais) tangente else Offset.Zero,
            if (Animacoes.normais) impulso else Offset.Zero,
            Velocidade.rigidez(TempoGaleria.rigidezVolta),
            abertura,
        )
        // A posição visível já está capturada. Enquanto a grade prepara a miniatura,
        // a mídia permanece exatamente onde foi solta.
        scope.launch { posicao.stop() }
    }

    fun aplicar(modifier: Modifier, atual: Boolean): Modifier = modifier.graphicsLayer {
        val volta = saida
        val restante = volta?.restante(abertura) ?: 1f
        val deslocamento = volta?.deslocamento(restante) ?: posicao.value
        val q = arrasto(deslocamento)
        clip = true
        val canto = 1f - abertura * (1f - 0.65f * q)
        shape = if (atual) RoundedCornerShape(14.dp * canto) else RectangleShape
        translationX = largura * deslocamento.x
        translationY = altura * deslocamento.y.coerceIn(0f, 0.14f)
        scaleX = 1f - 0.18f * q
        scaleY = scaleX
        if (Animacoes.normais) {
            var x = (deslocamento.x * 16f).coerceIn(-1f, 1f)
            var y = q
            if (volta != null) {
                // sharedBounds mede a caixa antes da transformação da camada.
                val destino = TempoGaleria.direcao
                val dx = destino.x / largura - volta.origem.x
                val dy = destino.y / altura - volta.origem.y
                x = volta.inclinacao(x, volta.origem.x * 16f, dx * 2.5f, restante)
                y = volta.inclinacao(y, arrasto(volta.origem), -dy * 2.5f, restante)
            }
            transformOrigin = TransformOrigin(0.5f + 0.15f * x, 0.5f + 0.22f * y)
            cameraDistance = 18f * density
            rotationX = 14f * y
            rotationY = -7f * x
            rotationZ = 3f * x
        } else {
            rotationX = 0f
            rotationY = 0f
            rotationZ = 0f
            transformOrigin = TransformOrigin.Center
        }
    }
}
