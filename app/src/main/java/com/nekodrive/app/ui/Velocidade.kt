package com.nekodrive.app.ui

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/** A duração varia com 1/v. A frequência de uma mola varia com a raiz da rigidez. */
internal object Velocidade {
    const val MIN = 5
    const val NORMAL = 10
    const val MAX = 15
    var decimos by mutableIntStateOf(NORMAL)
        private set
    fun definir(valor: Int) { decimos = valor.coerceIn(MIN, MAX) }
    private val fator get() = decimos / 10f
    fun tempo(ms: Int) = (ms / fator).roundToInt()
    fun rigidez(k: Float) = k * fator * fator
}

internal fun <T> transicao(
    durationMillis: Int,
    delayMillis: Int = 0,
    easing: Easing = FastOutSlowInEasing,
) = tween<T>(Velocidade.tempo(durationMillis), Velocidade.tempo(delayMillis), easing)

internal fun <T> mola(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium,
    visibilityThreshold: T? = null,
) = spring(dampingRatio, Velocidade.rigidez(stiffness), visibilityThreshold)
