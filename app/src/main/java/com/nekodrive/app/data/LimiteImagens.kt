package com.nekodrive.app.data

import coil.ImageLoader
import coil.decode.BitmapFactoryDecoder
import coil.decode.Decoder
import coil.decode.ImageDecoderDecoder
import coil.fetch.SourceResult
import coil.intercept.Interceptor
import coil.request.ImageResult
import coil.request.Options
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** Reduzir a capacidade não cancela o que já começou. A espera é suspensa e cancelável. */
internal class Limite(inicial: Int) {
    private data class Estado(val maximo: Int, val ativos: Int)
    private val estado = MutableStateFlow(Estado(inicial, 0))

    fun ajustar(maximo: Int) {
        estado.update { if (it.maximo == maximo) it else it.copy(maximo = maximo) }
    }

    suspend fun <T> executar(bloco: suspend () -> T): T {
        while (true) {
            val antes = estado.first { it.ativos < it.maximo }
            if (estado.compareAndSet(antes, antes.copy(ativos = antes.ativos + 1))) break
        }
        return try {
            bloco()
        } finally {
            estado.update { it.copy(ativos = it.ativos - 1) }
        }
    }
}

/** Uma fila para a grade. O item aberto não espera pelas transferências das miniaturas. */
class LimiteImagens : Interceptor {
    private val miniaturas = Limite(4)
    private val gifs = Limite(1)
    private val decodificacoes = Limite(2)

    fun ajustar(quantidade: Int) {
        miniaturas.ajustar((quantidade * 2).coerceIn(2, 6))
        decodificacoes.ajustar(quantidade)
    }

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val chave = chain.request.diskCacheKey.orEmpty()
        return when {
            chave.startsWith("miniatura-arq-") -> gifs.executar { chain.proceed(chain.request) }
            chave.startsWith("miniatura-") || chave.startsWith("capa-") ->
                miniaturas.executar { chain.proceed(chain.request) }
            else -> chain.proceed(chain.request)
        }
    }

    // Compartilha o limite entre o decodificador de animações e o de imagens estáticas.
    val fabrica = object : Decoder.Factory {
        private val animado = ImageDecoderDecoder.Factory()
        private val bitmap = BitmapFactoryDecoder.Factory()
        override fun create(result: SourceResult, options: Options, imageLoader: ImageLoader): Decoder {
            val decoder = animado.create(result, options, imageLoader) ?: bitmap.create(result, options, imageLoader)
            return Decoder { decodificacoes.executar { decoder.decode() } }
        }
    }
}
