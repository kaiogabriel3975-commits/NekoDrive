package com.nekodrive.app.ui.galeria

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.nekodrive.app.ui.Animacoes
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
    private var inicioVolta = 1f
    var largura = 1f
    var altura = 1f
    val rastreador = VelocityTracker()
    var lateral = 0f
    var pinca = false
    var distancia = 0f
        private set

    private val abertura get() = expansao.value.coerceIn(0f, 1f)
    private val arrasto get() = (posicao.value.y / FisicaGaleria.LIMITE).coerceIn(0f, 1f)
    val fundo get() = abertura * (1f - 0.55f * arrasto)
    val controles get() = abertura * (1f - 1.45f * arrasto).coerceIn(0f, 1f)
    private val canto get() = 1f - abertura * (1f - 0.65f * arrasto)

    fun iniciar() { distancia = 0f }

    fun mover(delta: Float) {
        if (pinca || TempoGaleria.fechando) return
        distancia = (distancia + delta / altura).coerceIn(0f, 1f)
        val y = FisicaGaleria.vertical(distancia)
        val x = if (Animacoes.normais) FisicaGaleria.lateral(lateral / largura, y / FisicaGaleria.LIMITE) else 0f
        val alvo = Offset(x, y)
        // Animatable preserva a velocidade ao trocar o alvo, inclusive ao inverter o gesto.
        scope.launch {
            if (Animacoes.normais) posicao.animateTo(alvo, spring(0.9f, 640f, precisao))
            else posicao.snapTo(alvo)
        }
    }

    fun soltar(fechar: Boolean, velocidade: Float, vx: Float = 0f) {
        if (fechar) {
            inicioVolta = abertura.coerceAtLeast(0.001f)
            TempoGaleria.iniciarVolta(velocidade)
        }
        val impulso = Offset(
            (vx * 0.15f).coerceIn(-0.7f, 0.7f),
            FisicaGaleria.impulsoY(distancia, velocidade),
        )
        distancia = 0f
        scope.launch {
            posicao.animateTo(
                Offset.Zero,
                Animacoes.espec(spring(if (fechar) 0.95f else 0.9f, if (fechar) 320f else 300f, precisao), tween(120)),
                initialVelocity = if (Animacoes.normais) impulso else Offset.Zero,
            )
        }
    }

    fun aplicar(modifier: Modifier, atual: Boolean): Modifier = modifier.graphicsLayer {
        clip = true
        shape = if (atual) RoundedCornerShape(14.dp * canto) else RectangleShape
        val volta = TempoGaleria.fechando
        val restante = if (volta) (abertura / inicioVolta).coerceIn(0f, 1f) else 1f
        val q = arrasto * restante
        val deslocamento = posicao.value
        translationX = largura * deslocamento.x * restante
        translationY = altura * deslocamento.y.coerceIn(0f, 0.14f) * restante
        scaleX = 1f - 0.18f * q
        scaleY = scaleX
        if (Animacoes.normais) {
            val arco = FisicaGaleria.arco(restante)
            val destino = TempoGaleria.direcao
            val x = (deslocamento.x * 16f * restante + arco * destino.x * 2.5f / largura).coerceIn(-1f, 1f)
            val y = (q - arco * destino.y * 2.5f / altura).coerceIn(-1f, 1f)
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
