package com.nekodrive.app.ui.local

import android.Manifest
import android.app.Application
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.Fetcher
import coil.request.ImageRequest
import coil.request.Options
import com.nekodrive.app.data.drive.DriveFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun permissoesLocais(sdk: Int) = when {
    sdk >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    sdk >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

internal data class PastaLocal(val volume: String, val caminho: String) {
    val nome get() = caminho.trimEnd('/').substringAfterLast('/').ifBlank { volume }
    val chave get() = "local:$volume:$caminho"
}

internal data class RegistroLocal(val pasta: PastaLocal, val arquivo: DriveFile, val data: Long)
internal class ColecaoLocal(registros: List<RegistroLocal>) {
    val todos: List<DriveFile>
    val pastas: Map<PastaLocal, List<DriveFile>>
    val albuns: List<PastaLocal>

    init {
        val ordenados = registros.sortedByDescending { it.data }
        todos = ordenados.map { it.arquivo }
        pastas = ordenados.groupBy({ it.pasta }, { it.arquivo })
        albuns = pastas.keys.toList()
    }
}

/** O Android entrega uma amostra da foto ou um quadro do vídeo. A fila e o cache são os do Coil. */
internal data class MiniaturaLocal(val uri: String) {
    object Fabrica : Fetcher.Factory<MiniaturaLocal> {
        override fun create(data: MiniaturaLocal, options: Options, imageLoader: ImageLoader) = Fetcher {
            withContext(Dispatchers.IO) {
                val ctx = options.context
                val bitmap = ctx.contentResolver.loadThumbnail(Uri.parse(data.uri), Size(384, 384), null)
                DrawableResult(BitmapDrawable(ctx.resources, bitmap), true, DataSource.DISK)
            }
        }
    }
}

internal fun pedidoMiniaturaLocal(ctx: Context, arquivo: DriveFile): ImageRequest {
    val chave = "miniatura-local-${arquivo.id}-${arquivo.modifiedTime}"
    return ImageRequest.Builder(ctx)
        .data(MiniaturaLocal(requireNotNull(arquivo.uriLocal)))
        .memoryCacheKey(chave).diskCacheKey(chave).build()
}

/** A lista é local ao aparelho, inclusive quando a conta do Drive muda. */
internal class BibliotecaLocal(app: Application) : AndroidViewModel(app) {
    private val resolver = app.contentResolver
    private val preferencias = app.getSharedPreferences("biblioteca_local", Context.MODE_PRIVATE)
    var agrupar by mutableStateOf(preferencias.getBoolean("agrupar", true))
        private set
    var aberta by mutableStateOf<PastaLocal?>(null)
    var colecao by mutableStateOf(ColecaoLocal(emptyList()))
        private set
    var acesso by mutableStateOf(emptySet<String>())
        private set
    var carregando by mutableStateOf(false)
        private set
    var falhou by mutableStateOf(false)
        private set
    private var tarefa: Job? = null
    private var sinal: CancellationSignal? = null
    private var observando = false
    private val alteracoes = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) { if (observando) atualizar(300) }
    }

    fun modo(pastas: Boolean) {
        aberta = null
        agrupar = pastas
        preferencias.edit().putBoolean("agrupar", pastas).apply()
    }

    fun parar() {
        if (observando) resolver.unregisterContentObserver(alteracoes)
        observando = false
        tarefa?.cancel()
        sinal?.cancel()
        carregando = false
    }

    fun atualizar(espera: Long = 0) {
        val ctx = getApplication<Application>()
        val atuais = permissoesLocais(Build.VERSION.SDK_INT).filterTo(mutableSetOf()) {
            ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
        }
        tarefa?.cancel()
        sinal?.cancel()
        if (acesso != atuais) colecao = ColecaoLocal(emptyList())
        acesso = atuais
        if (atuais.isEmpty()) {
            parar()
            aberta = null
            return
        }
        if (!observando) {
            resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, alteracoes)
            resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, alteracoes)
            observando = true
        }
        val cancelar = CancellationSignal()
        sinal = cancelar
        carregando = true
        falhou = false
        tarefa = viewModelScope.launch {
            delay(espera)
            try {
                val resultado = withContext(Dispatchers.IO) {
                    val lista = mutableListOf<RegistroLocal>()
                    val parcial = Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED in atuais
                    if (Build.VERSION.SDK_INT < 33 || parcial || Manifest.permission.READ_MEDIA_IMAGES in atuais)
                        consultar(false, lista, cancelar)
                    if (Build.VERSION.SDK_INT < 33 || parcial || Manifest.permission.READ_MEDIA_VIDEO in atuais)
                        consultar(true, lista, cancelar)
                    ColecaoLocal(lista)
                }
                colecao = resultado
                if (aberta !in resultado.pastas) aberta = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                colecao = ColecaoLocal(emptyList())
                falhou = true
            } finally {
                if (cancelar === sinal) carregando = false
            }
        }
    }

    private suspend fun consultar(video: Boolean, lista: MutableList<RegistroLocal>, cancelar: CancellationSignal) {
        val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val campos =
            arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.VOLUME_NAME,
                MediaStore.MediaColumns.RELATIVE_PATH, MediaStore.MediaColumns.WIDTH, MediaStore.MediaColumns.HEIGHT)
        val projecao = if (video) campos + MediaStore.MediaColumns.DURATION else campos
        val filtro = "is_pending=0 AND is_trashed=0 AND _size>0"
        val contexto = currentCoroutineContext()
        requireNotNull(resolver.query(base, projecao, filtro, null, null, cancelar)).use { cursor ->
            while (cursor.moveToNext()) {
                contexto.ensureActive()
                val volume = cursor.getString(5) ?: MediaStore.VOLUME_EXTERNAL
                val colecao = if (video) MediaStore.Video.Media.getContentUri(volume) else MediaStore.Images.Media.getContentUri(volume)
                val uri = ContentUris.withAppendedId(colecao, cursor.getLong(0)).toString()
                val data = cursor.getLong(4)
                val arquivo = DriveFile("local:$uri", cursor.getString(1) ?: cursor.getLong(0).toString(),
                    cursor.getString(2) ?: if (video) "video/*" else "image/*", cursor.getLong(3),
                    data.toString(), null, larguraVideo = cursor.getInt(7), alturaVideo = cursor.getInt(8),
                    uriLocal = uri, duracaoLocal = if (video) cursor.getLong(9) else 0L)
                lista.add(RegistroLocal(PastaLocal(volume, cursor.getString(6).orEmpty()), arquivo, data))
            }
        }
    }

    override fun onCleared() { parar() }
}
