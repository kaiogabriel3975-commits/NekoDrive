package com.nekodrive.app.ui.drive

import android.graphics.Bitmap
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Color
import coil.request.ImageRequest
import coil.request.repeatCount

/** Mapa com limite: ao passar de [maximo] entradas descarta a usada há mais tempo. Seguro entre threads. */
private class MapaLimitado<K, V>(private val maximo: Int) {
    private val mapa = object : LinkedHashMap<K, V>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > maximo
    }

    @Synchronized fun obter(chave: K): V? = mapa[chave]
    @Synchronized fun guardar(chave: K, valor: V) { mapa[chave] = valor }
}

private const val LIMITE_MAPAS = 4000

/** Cor mais frequente de cada miniatura, guardada para não recalcular ao rolar a lista. */
object CoresMidia {
    private class Entrada(val versao: String?, val cores: CoresImagem)
    private val mapa = MapaLimitado<String, Entrada>(LIMITE_MAPAS)
    fun obter(id: String): Color? = mapa.obter(id)?.cores?.dominante
    fun obterForte(id: String): Color? = mapa.obter(id)?.cores?.forte
    fun atual(id: String, versao: String?) = mapa.obter(id)?.takeIf { it.versao == versao }?.cores

    private val calculo = Dispatchers.Default.limitedParallelism(2)
    suspend fun analisar(id: String, versao: String?, bitmap: Bitmap): CoresImagem = withContext(calculo) {
        atual(id, versao) ?: coresDaImagem(bitmap).also {
            if (it.dominante != Color.Unspecified) mapa.guardar(id, Entrada(versao, it))
        }
    }
}

/** As duas cores que definem o clima de uma imagem: a que mais aparece e a mais forte. */
class CoresImagem(val dominante: Color, val forte: Color)

/** Proporção (largura/altura) de cada miniatura já carregada: a galeria usa para abrir direto no formato certo. */
object ProporcoesMidia {
    private val mapa = MapaLimitado<String, Float>(LIMITE_MAPAS)
    fun obter(id: String): Float? = mapa.obter(id)
    fun guardar(id: String, drawable: Drawable) {
        val w = drawable.intrinsicWidth
        val h = drawable.intrinsicHeight
        if (w > 0 && h > 0) mapa.guardar(id, w.toFloat() / h.toFloat())
    }
}

/** Cor mais presente e cor mais forte (quantidade x saturação x brilho) numa única passada pela amostra reduzida. */
fun coresDaImagem(bitmap: Bitmap): CoresImagem {
    val pequeno = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
    val grupos = HashMap<Int, IntArray>() // faixa -> [quantidade, soma R, soma G, soma B]
    val pixels = IntArray(24 * 24)
    pequeno.getPixels(pixels, 0, 24, 0, 0, 24, 24)
    if (pequeno !== bitmap) pequeno.recycle()
    for (c in pixels) {
        if ((c ushr 24) < 128) continue
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        val faixa = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
        val g4 = grupos.getOrPut(faixa) { IntArray(4) }
        g4[0]++; g4[1] += r; g4[2] += g; g4[3] += b
    }
    var melhor: IntArray? = null
    var maisForte: IntArray? = null
    var pontosForte = -1f
    for (g in grupos.values) {
        if (melhor == null || g[0] > melhor[0]) melhor = g
        val n = g[0].toFloat()
        val r = g[1] / n / 255f; val gg = g[2] / n / 255f; val b = g[3] / n / 255f
        val alto = maxOf(r, gg, b)
        val sat = if (alto > 0f) (alto - minOf(r, gg, b)) / alto else 0f
        val pontos = n * (0.15f + sat) * (0.35f + alto)
        if (pontos > pontosForte) { pontosForte = pontos; maisForte = g }
    }
    val m = melhor ?: return CoresImagem(Color.Unspecified, Color.Unspecified)
    val f = maisForte ?: m
    return CoresImagem(media(m), media(f))
}

private fun media(g: IntArray): Color {
    val n = g[0].toFloat()
    return Color(g[1] / n / 255f, g[2] / n / 255f, g[3] / n / 255f)
}

/** GIFs e imagens animadas repetem para sempre enquanto estiverem na tela. */
fun ImageRequest.Builder.emLoop(): ImageRequest.Builder = this.repeatCount(AnimatedImageDrawable.REPEAT_INFINITE)
