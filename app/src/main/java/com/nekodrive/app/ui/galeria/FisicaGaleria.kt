package com.nekodrive.app.ui.galeria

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
