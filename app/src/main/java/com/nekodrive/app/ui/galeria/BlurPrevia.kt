package com.nekodrive.app.ui.galeria

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.nekodrive.app.ui.Animacoes
import com.nekodrive.app.ui.previaAndroid11

/** A escala real da prévia funciona nos dois sentidos, inclusive ao interromper um gesto.
 * O recorte final da grade (no máximo meia tela) já deve estar nítido. */
internal fun raioPreviaDp(lado: Float, janela: Int, leve: Boolean): Float {
    if (janela <= 0) return 0f
    val ampliacao = ((lado / janela - 0.5f) / 0.45f).coerceIn(0f, 1f)
    return ampliacao * if (leve) 5f else 10f
}

/** Somente na miniatura ampliada. O indicador de progresso e a mídia real ficam fora da camada. */
@Composable
internal fun Modifier.blurPrevia(intensidade: () -> Float = { 1f }): Modifier {
    if (android.os.Build.VERSION.SDK_INT < 31) return previaAndroid11(intensidade)
    val janela = LocalView.current
    return graphicsLayer {
        val raio = raioPreviaDp(size.maxDimension, minOf(janela.width, janela.height), Animacoes.leves).dp.toPx() * intensidade()
        renderEffect = if (raio >= 0.5f) BlurEffect(raio, raio, TileMode.Clamp) else null
    }
}
