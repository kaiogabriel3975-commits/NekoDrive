@file:OptIn(dev.chrisbanes.haze.ExperimentalHazeApi::class)

package com.nekodrive.app.ui

import dev.chrisbanes.haze.HazeInputScale

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/** Estado e estilo do efeito de vidro (desfoque do que passa por baixo das barras). */
class Vidro(
    val estado: HazeState,
    val estilo: HazeStyle,
    val estiloCabecalho: HazeStyle = estilo,
    /** Cor usada no lugar do blur quando o efeito de vidro está desligado nos ajustes. */
    val fundoSolido: Color = Color.DarkGray,
)

val LocalVidro = staticCompositionLocalOf<Vidro?> { null }

/** Falso quando o usuário desliga o efeito de vidro (blur) nos ajustes. */
val LocalVidroAtivo = staticCompositionLocalOf { true }

private val FILTRO_SATURACAO = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.35f) })

/** Uma única tinta, nunca alterada depois de criada: o saveLayer grava uma cópia dela no desenho. */
private val TINTA_SATURACAO = Paint().apply { colorFilter = FILTRO_SATURACAO }

/** Aumenta em 35% a saturação de tudo que é desenhado por dentro (usado em todos os blurs). */
fun Modifier.saturar(): Modifier = this.drawWithContent {
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(0f, 0f, size.width, size.height), TINTA_SATURACAO)
        drawContent()
        canvas.restore()
    }
}

/** Reduz só a textura do fundo, preservando os textos e ícones em resolução nativa. */
@Composable
internal fun escalaVidro(): HazeInputScale {
    val escala = LocalQualidade.current.escala
    val percentual = if (LocalRolando.current) minOf(escala, 50) else escala
    return HazeInputScale.Fixed(percentual / 100f)
}

@Composable
private fun Modifier.saturacaoVidro(): Modifier = if (LocalQualidade.current.escala <= 25) this else saturar()

/** Desfoca o que está por baixo deste componente (barras, círculos, pílulas), com +35% de saturação. */
@Composable
fun Modifier.vidro(dentroDaFonte: Boolean = false): Modifier {
    val v = LocalVidro.current ?: return this
    if (!LocalVidroAtivo.current || (android.os.Build.VERSION.SDK_INT < 31 && dentroDaFonte)) return this.background(v.fundoSolido.copy(alpha = 0.85f))
    if (android.os.Build.VERSION.SDK_INT < 31) return vidroAndroid11(v, gradiente = false)
    val escala = escalaVidro()
    return this.saturacaoVidro().hazeEffect(state = v.estado, style = v.estilo) {
        inputScale = escala
        blurEnabled = true // o Haze deixa o blur desligado no Android 12 por padrão
    }
}

/** Desfoque em gradiente: intenso no topo e sumindo para baixo (cabeçalho), com +35% de saturação. */
@Composable
fun Modifier.vidroGradiente(): Modifier {
    val v = LocalVidro.current ?: return this
    // sem blur: gradiente mais forte no topo e sumindo para baixo; preto no tema escuro, branco no claro
    if (!LocalVidroAtivo.current) {
        val claro = MaterialTheme.colorScheme.surface.luminance() > 0.5f
        val base = if (claro) Color.White else Color.Black
        return this.background(Brush.verticalGradient(listOf(base.copy(alpha = 0.75f), Color.Transparent)))
    }
    if (android.os.Build.VERSION.SDK_INT < 31) return vidroAndroid11(v, gradiente = true)
    val escala = escalaVidro()
    return this.saturacaoVidro().hazeEffect(state = v.estado, style = v.estiloCabecalho) {
        inputScale = escala
        blurEnabled = true
        progressive = HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f)
    }
}

/** Marca o conteúdo que rola por baixo do vidro. Não pode conter componentes com [vidro]. */
@Composable
fun Modifier.fonteVidro(): Modifier {
    val v = LocalVidro.current ?: return this
    if (!LocalVidroAtivo.current) return this
    return this.hazeSource(state = v.estado)
}

/**
 * Área no topo da tela onde ficam botões flutuantes (cada um com o próprio vidro). Não tem fundo:
 * informa a própria altura para a lista começar abaixo dela e rolar por baixo.
 */
@Composable
fun FaixaVidro(
    topo: Dp,
    aoMedir: (Dp) -> Unit,
    modifier: Modifier = Modifier,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val densidade = LocalDensity.current
    Column(
        modifier.padding(top = topo).fillMaxWidth()
            .onSizeChanged { aoMedir(with(densidade) { it.height.toDp() }) },
        content = conteudo,
    )
}
