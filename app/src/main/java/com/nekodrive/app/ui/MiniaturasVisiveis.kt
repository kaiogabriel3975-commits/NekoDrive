package com.nekodrive.app.ui

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.nekodrive.app.ui.drive.CoresMidia
import com.nekodrive.app.ui.drive.DriveViewModel
import com.nekodrive.app.ui.galeria.AmbienteLuz
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import com.nekodrive.app.data.cache.GifLeve
import java.io.File
import kotlinx.coroutines.flow.collectLatest

internal val LocalGifsAtivos = compositionLocalOf { emptyMap<String, File?>() }
internal data class MiniaturasVisiveis(val rolando: Boolean = false, val animados: Map<String, File?> = emptyMap())

/** A lista do Drive usa uma grade de uma coluna. Favoritos e Lixeira também podem usar LazyColumn. */
@Composable
internal fun observarMiniaturas(vm: DriveViewModel, destino: Destino, luz: AmbienteLuz?): MiniaturasVisiveis {
    val chave = when (destino) {
        Destino.Drive -> if (vm.buscando) "busca" else vm.pilha.last().id
        Destino.Favoritos -> "favoritos"
        Destino.Lixeira -> "lixeira"
        Destino.Local, Destino.Config -> return MiniaturasVisiveis()
    }
    val emLista = destino == Destino.Lixeira || (destino == Destino.Favoritos && !vm.grade)
    val lista = if (emLista) vm.estadoLista(chave) else null
    val grade = if (emLista) null else vm.estadoGrade(chave)
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current.applicationContext
    val limite = if (vm.animarGifs && vm.visualizador == null) LocalQualidade.current.gifs else 0
    val rolando = lista?.isScrollInProgress ?: (grade?.isScrollInProgress == true)
    var ativos by remember(grade, lista, limite) { mutableStateOf(emptyMap<String, File?>()) }
    if (luz != null) {
        DisposableEffect(luz, grade, lista) {
            luz.fontes = { grupo ->
                fun emitir(chave: Any, x: Float, y: Float, w: Float, h: Float) {
                    val id = chave as? String ?: return
                    val cor = CoresMidia.obter(id) ?: return
                    grupo.fonte(x, y, x + w, y + h, cor, CoresMidia.obterForte(id) ?: cor)
                }
                grade?.layoutInfo?.visibleItemsInfo?.forEach {
                    emitir(it.key, it.offset.x.toFloat(), it.offset.y.toFloat(), it.size.width.toFloat(), it.size.height.toFloat())
                }
                lista?.layoutInfo?.visibleItemsInfo?.forEach {
                    emitir(it.key, 0f, it.offset.toFloat(), luz.largura, it.size.toFloat())
                }
            }
            luz.mudou()
            onDispose { luz.fontes = null; luz.mudou() }
        }
        LaunchedEffect(luz, grade, lista) {
            snapshotFlow { grade?.layoutInfo ?: lista?.layoutInfo }.collect { luz.mudou() }
        }
    }
    if (limite > 0) {
        LaunchedEffect(grade, lista, limite, ciclo, destino) {
            ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    snapshotFlow {
                        if (lista?.isScrollInProgress == true || grade?.isScrollInProgress == true) emptyList()
                        else {
                            val itens = when (destino) {
                                Destino.Drive -> vm.itens
                                Destino.Favoritos -> vm.favoritosVisiveis
                                Destino.Lixeira -> vm.lixeira
                                else -> emptyList()
                            }
                            val indices = grade?.layoutInfo?.visibleItemsInfo?.map { it.index }
                                ?: lista?.layoutInfo?.visibleItemsInfo?.map { it.index }.orEmpty()
                            indices.asSequence().mapNotNull { itens.getOrNull(it) }
                                .filter { it.mimeType == "image/gif" }.toList()
                        }
                    }.collectLatest { visiveis ->
                        ativos = emptyMap()
                        if (visiveis.isNotEmpty()) {
                            delay(300)
                            ativos = withContext(Dispatchers.IO) {
                                buildMap<String, File?> {
                                    for (f in visiveis) {
                                        val leve = GifLeve.pronto(context, f.id, f.modifiedTime)
                                        if (leve != null || permiteGifOriginal(f.size)) put(f.id, leve)
                                        if (size == limite) break
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    ativos = emptyMap()
                }
            }
        }
    }
    return MiniaturasVisiveis(rolando, if (rolando) emptyMap() else ativos)
}
