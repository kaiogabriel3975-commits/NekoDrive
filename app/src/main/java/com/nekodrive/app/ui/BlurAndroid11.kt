package com.nekodrive.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nekodrive.app.ui.galeria.raioPreviaDp
import kotlin.math.ceil

internal fun tamanhoReduzido(lado: Float, divisor: Float) =
    ceil(lado / divisor.coerceAtLeast(1f)).toInt().coerceAtLeast(1)

/**
 * Android 11: a GPU reduz a região em etapas e a amplia com filtragem bilinear.
 * As camadas persistem entre desenhos. Não há leitura de pixels nem relógio de animação.
 */
private class FiltroLeve(val a: GraphicsLayer, val b: GraphicsLayer, val c: GraphicsLayer) {
    init {
        a.compositingStrategy = CompositingStrategy.Offscreen
        b.compositingStrategy = CompositingStrategy.Offscreen
        c.compositingStrategy = CompositingStrategy.Offscreen
    }

    private val mascara = Brush.verticalGradient(listOf(Color.Black, Color.Transparent))

    fun desenhar(tela: DrawScope, passo: Float, gradiente: Boolean, opacidade: Float, fonte: DrawScope.() -> Unit) {
        with(tela) {
            val w = size.width
            val h = size.height
            if (w < 1f || h < 1f) return
            fun reduzido(fator: Float) = IntSize(tamanhoReduzido(w, fator), tamanhoReduzido(h, fator))
            val inicio = reduzido(passo / 4f)
            val meio = reduzido(passo / 2f)
            val fim = reduzido(passo)
            a.record(size = inicio) {
                scale(inicio.width / w, inicio.height / h, Offset.Zero) { fonte() }
            }
            b.record(size = meio) {
                scale(meio.width.toFloat() / inicio.width, meio.height.toFloat() / inicio.height, Offset.Zero) {
                    drawLayer(a)
                }
            }
            c.record(size = fim) {
                scale(fim.width.toFloat() / meio.width, fim.height.toFloat() / meio.height, Offset.Zero) {
                    drawLayer(b)
                }
                if (gradiente) drawRect(mascara, blendMode = BlendMode.DstIn)
            }
            c.alpha = opacidade
            scale(w / fim.width, h / fim.height, Offset.Zero) { drawLayer(c) }
        }
    }
}

@Composable
private fun lembrarFiltro(): FiltroLeve {
    val a = rememberGraphicsLayer()
    val b = rememberGraphicsLayer()
    val c = rememberGraphicsLayer()
    return remember(a, b, c) { FiltroLeve(a, b, c) }
}

/** O Haze já guarda a camada do conteúdo. Só reamostramos a região sob cada peça. */
@Composable
internal fun Modifier.vidroAndroid11(vidro: Vidro, gradiente: Boolean): Modifier {
    val filtro = lembrarFiltro()
    val view = LocalView.current
    val local = remember { IntArray(2) }
    var pos by remember { mutableStateOf(Offset.Unspecified) }
    val raio = if (gradiente) vidro.estiloCabecalho.blurRadius else vidro.estilo.blurRadius
    val economico = Animacoes.leves || LocalQualidade.current.escala <= 25
    val tinta = vidro.fundoSolido.copy(alpha = if (vidro.fundoSolido == Color.Black) 0.42f else 0.55f)
    return onGloballyPositioned {
        view.getLocationOnScreen(local)
        val tela = Offset(local[0].toFloat(), local[1].toFloat())
        view.getLocationInWindow(local)
        pos = it.positionInWindow() + tela - Offset(local[0].toFloat(), local[1].toFloat())
    }.drawWithContent {
        val areas = vidro.estado.areas
        if (pos.isSpecified && areas.isNotEmpty()) {
            val passo = (raio.toPx() * if (economico) 0.65f else 0.5f).coerceIn(8f, 48f)
            filtro.desenhar(this, passo, gradiente, 1f) {
                for (area in areas) {
                    val camada = area.contentLayer ?: continue
                    if (camada.isReleased || !area.positionOnScreen.isSpecified) continue
                    val origem = area.positionOnScreen - pos
                    translate(origem.x, origem.y) { drawLayer(camada) }
                }
            }
        }
        if (!gradiente) drawRect(tinta)
        drawContent()
    }
}

/** Apenas a prévia. A camada original registra os comandos uma vez, sem copiar o bitmap. */
@Composable
internal fun Modifier.previaAndroid11(): Modifier {
    val janela = LocalView.current
    val original = rememberGraphicsLayer()
    val filtro = lembrarFiltro()
    return drawWithContent {
        val leve = Animacoes.leves
        val raio = raioPreviaDp(size.maxDimension, minOf(janela.width, janela.height), leve)
        if (raio <= 0f || size.minDimension < 1f) {
            drawContent()
        } else {
            val intensidade = (raio / if (leve) 5f else 10f).coerceIn(0f, 1f)
            original.record { this@drawWithContent.drawContent() }
            if (intensidade < 1f) drawLayer(original)
            val passo = (if (leve) 6.dp else 12.dp).toPx().coerceIn(8f, 40f)
            filtro.desenhar(this, passo, false, intensidade) { drawLayer(original) }
        }
    }
}
