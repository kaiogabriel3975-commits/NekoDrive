package com.nekodrive.app.ui.galeria

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.exp
import kotlin.math.tanh

/** Posições em frações da tela e velocidades em telas por segundo. */
internal object FisicaGaleria {
    const val LIMITE = 0.11f
    private const val RESISTENCIA = 4.1f

    fun vertical(distancia: Float): Float =
        LIMITE * (1f - exp(-RESISTENCIA * distancia.coerceAtLeast(0f)))

    // A derivada da resistência reduz o impulso perto do limite do arrasto.
    fun impulsoY(distancia: Float, velocidade: Float): Float =
        ((LIMITE - vertical(distancia)) * RESISTENCIA * velocidade).coerceIn(-0.7f, 1.2f)

    fun lateral(distancia: Float, progresso: Float): Float =
        0.055f * tanh(3f * distancia) * progresso.coerceIn(0f, 1f)

    fun fechar(distancia: Float, velocidade: Float, altura: Float): Boolean =
        distancia > 0.171f || (distancia > 0f && velocidade > 2500f / altura)

    /** O giro acompanha o avanço da mola e zera nas duas pontas, inclusive numa volta interrompida. */
    fun arco(fracao: Float): Float {
        val t = fracao.coerceIn(0f, 1f)
        return 4f * t * (1f - t)
    }
}

/** Estado imutável na soltura. Os dois eixos usam a fase da transição compartilhada. */
internal class SaidaGaleria(
    val origem: Offset,
    private val velocidade: Offset,
    private val impulso: Offset,
    private val rigidez: Float,
    private val aberturaInicial: Float,
) {
    fun restante(abertura: Float): Float =
        (abertura / aberturaInicial.coerceAtLeast(0.0001f)).coerceIn(0f, 1f)

    fun deslocamento(restante: Float): Offset {
        if (restante >= 1f) return origem
        if (restante <= 0f) return Offset.Zero
        // No início da mola, avanço ≈ k*t²/2. O termo linear conserva a velocidade
        // da camada. A diferença para o impulso do dedo entra gradualmente, sem salto.
        val avanco = 1f - restante
        val tempo = sqrt(2f * avanco / rigidez)
        val tangente = velocidade * tempo + (impulso - velocidade) * (0.04f * avanco)
        return (origem + tangente) * restante
    }

    /** Uma miniatura do lado oposto não deve endireitar bruscamente a mídia no meio do gesto. */
    fun inclinacao(gesto: Float, inicial: Float, destino: Float, restante: Float): Float {
        val peso = if (inicial * destino < 0f) (1f - 8f * abs(inicial)).coerceAtLeast(0f)
            else (1f - abs(inicial)).coerceAtLeast(0f)
        return (gesto + FisicaGaleria.arco(restante) * destino * peso).coerceIn(-1f, 1f)
    }
}
