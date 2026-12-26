package com.nekodrive.app.ui.galeria

import com.nekodrive.app.data.tr
import android.Manifest
import android.net.Uri
import com.nekodrive.app.ui.local.pedidoMiniaturaLocal
import androidx.compose.material.icons.rounded.CloudUpload
import android.app.KeyguardManager
import android.os.PowerManager
import com.nekodrive.app.deveContinuarAudio
import com.nekodrive.app.reproducaoSolicitada
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.TextureView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.nekodrive.app.ui.Voltar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import com.nekodrive.app.ReprodutorSegundoPlano
import com.nekodrive.app.ui.drive.CoresMidia
import com.nekodrive.app.ui.drive.coresDaImagem
import kotlinx.coroutines.Job
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.derivedStateOf
import com.nekodrive.app.ui.mola
import com.nekodrive.app.ui.transicao
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import com.nekodrive.app.ui.DialogoPreditivo
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.FileProvider
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nekodrive.app.data.drive.DriveFile
import com.nekodrive.app.ui.Animacoes
import com.nekodrive.app.ui.LocalVibrar
import com.nekodrive.app.ui.LocalVidro
import com.nekodrive.app.ui.LocalAnimarGifs
import com.nekodrive.app.ui.LocalRolando
import com.nekodrive.app.ui.LocalQualidade
import com.nekodrive.app.ui.LocalMiniaturasSoCache
import com.nekodrive.app.data.cache.GifLeve
import coil.request.CachePolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.nekodrive.app.ui.NomeUmaLinha
import com.nekodrive.app.ui.Vidro
import com.nekodrive.app.ui.abrirComOutroApp
import com.nekodrive.app.ui.abrirPlayerExterno
import com.nekodrive.app.ui.compartilharArquivo
import com.nekodrive.app.ui.drive.DriveViewModel
import com.nekodrive.app.ui.drive.FotosAbertas
import com.nekodrive.app.ui.drive.emLoop
import com.nekodrive.app.ui.drive.ProporcoesMidia
import com.nekodrive.app.ui.drive.TempoGaleria
import com.nekodrive.app.ui.drive.midiaBounds
import com.nekodrive.app.ui.fonteVidro
import com.nekodrive.app.ui.player.CastControle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val VELOCIDADES = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

private fun Context.encontrarActivity(): ComponentActivity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    return null
}

internal fun tempo(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val ss = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, ss) else "%02d:%02d".format(m, ss)
}

private data class PaginaSaindo(val id: String, val ativa: Int, val prepararTransicao: Boolean)

/**
 * Galeria em tela cheia: fotos e vídeos da pasta na mesma sequência, com deslize horizontal.
 * Fotos: zoom, copiar, compartilhar, baixar, favoritar, informações e excluir. Vídeos: player com gestos.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun Galeria(
    vm: DriveViewModel, dados: FotosAbertas, st: SharedTransitionScope, av: AnimatedVisibilityScope,
    abrindo: Boolean,
) {
    if (dados.fotos.isEmpty()) return
    val ctx = LocalContext.current
    val activity = remember(ctx) { ctx.encontrarActivity() }
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = dados.indice.coerceIn(0, dados.fotos.lastIndex)) { dados.fotos.size }
    var saida by remember { mutableStateOf<PaginaSaindo?>(null) }
    // Cancelar a inércia altera settledPage. Não inicie outro vídeo ou troque a prévia na saída.
    val ativa = (saida?.ativa ?: pager.settledPage).coerceIn(0, dados.fotos.lastIndex)
    val atual = dados.fotos[ativa]
    val doAparelho = atual.uriLocal != null
    val ehVideo = atual.isVideo
    val ehGif = atual.mimeType == "image/gif"
    val estadoAtual = vm.estadoDe(atual)

    var controles by remember { mutableStateOf(true) }
    var zoomado by remember { mutableStateOf(false) }
    // luz do ambiente para os reflexos das pílulas: posição e cor das mídias visíveis no pager
    val luz = remember { AmbienteLuz().also { it.zoomado = { zoomado } } }
    luz.pager = pager
    luz.fotos = dados.fotos
    luz.espaco = with(LocalDensity.current) { 16.dp.toPx() }
    luz.raioDp = 520f // distância grande o bastante para um vídeo 16:9 centralizado ainda acender a barra
    var emPip by remember(activity) { mutableStateOf(activity?.isInPictureInPictureMode == true) }
    var paisagem by remember { mutableStateOf(false) }
    var menu by remember { mutableIntStateOf(0) } // 0 fechado, 1 principal, 2 velocidade, 3 legendas, 4 resolução
    var arrastandoSlider by remember { mutableStateOf(false) }
    var posSlider by remember { mutableFloatStateOf(0f) }
    var confirmarExclusao by remember { mutableStateOf(false) }

    val expansao = av.transition.animateFloat(
        transitionSpec = {
            val abre = targetState == EnterExitState.Visible
            Animacoes.espec(
                mola(
                    dampingRatio = if (abre) TempoGaleria.AMORTECIMENTO_ABRIR else TempoGaleria.AMORTECIMENTO_FECHAR,
                    stiffness = if (abre) TempoGaleria.RIGIDEZ_ABRIR else TempoGaleria.rigidezVolta,
                    visibilityThreshold = TempoGaleria.PRECISAO,
                ),
                transicao(if (abre) 250 else 180),
            )
        },
        label = "expansaoGaleria",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    val movimento = remember(scope, expansao) { MovimentoGaleria(scope, expansao) }
    val ctrlRef = remember { mutableStateOf<ControleVideo?>(null) }
    // O overlay de sharedBounds ignora o recorte do pager. Ao deslizar, só o pager
    // posiciona as páginas, mesmo se a grade ainda estiver saindo por baixo.
    val idInicial = remember { atual.id }
    val idSaida = saida?.id
    val fechando = idSaida != null
    val deslizando by remember(pager) {
        derivedStateOf { pager.isScrollInProgress || pager.currentPageOffsetFraction != 0f }
    }
    var aberturaInterrompida by remember { mutableStateOf(false) }
    if (abrindo && deslizando) SideEffect { aberturaInterrompida = true }
    val idCompartilhado = midiaCompartilhada(
        idInicial, atual.id, abrindo, deslizando, aberturaInterrompida, idSaida,
    )
    DisposableEffect(Unit) { onDispose { TempoGaleria.fechando = false } }

    fun fechar(velocidade: Float = 0f, vx: Float = 0f) {
        if (saida != null) return
        // Interrompa a rolagem no ponto visível, sem centralizar a página nem ir ao alvo do fling.
        val indice = pager.currentPage.coerceIn(0, dados.fotos.lastIndex)
        val id = dados.fotos[indice].id
        val preparar = deslizando || idCompartilhado != id
        saida = PaginaSaindo(id, ativa, preparar)
        if (deslizando) pager.requestScrollToPage(indice, pager.currentPageOffsetFraction)
        vm.indiceFoto(indice)
        movimento.fechar(velocidade, vx)
        ctrlRef.value?.player?.pause()
        if (!preparar) vm.fecharFoto()
    }

    // Durante o deslize não há sharedBounds. Recomponha a origem antes de revelar a grade.
    if (saida?.prepararTransicao == true) {
        LaunchedEffect(idSaida) { vm.fecharFoto() }
    }

    // Vidro com blur da galeria: o pager é a fonte; botões e pílulas desfocam o que passa por baixo
    val vidroEstado = remember { HazeState() }
    val vidroEstilo = HazeStyle(
        backgroundColor = Color.Black,
        tint = HazeTint(Color.Black.copy(alpha = 0.35f)),
        blurRadius = 20.dp * (when (vm.blurIntensidade) { 0 -> 0.5f; 2 -> 1.5f; else -> 1f }),
        noiseFactor = 0f,
    )
    val vidroLocal = remember(vidroEstado, vidroEstilo) { Vidro(vidroEstado, vidroEstilo, fundoSolido = Color.Black) }

    // ---------- controlador do vídeo ativo ----------
    val ctrl: ControleVideo? = if (ehVideo) {
        remember(atual.id) { ControleVideo(ctx, vm, atual, vm.legendasDe(atual), scope) }
    } else {
        null
    }
    val ultimoCtrl = remember { mutableStateOf<ControleVideo?>(null) }
    if (ctrl != null) SideEffect { ultimoCtrl.value = ctrl }
    SideEffect { ctrlRef.value = ctrl }
    DisposableEffect(ctrl) {
        ctrl?.iniciar()
        onDispose {
            if (ctrl != null && ReprodutorSegundoPlano.player === ctrl.player) ReprodutorSegundoPlano.parar(ctx)
            ctrl?.liberar()
        }
    }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ctrl, ciclo) {
        if (ctrl != null) ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                ctrl.passo(!arrastandoSlider)
                delay(300)
            }
        }
    }
    if (ctrl != null && !doAparelho) {
        DisposableEffect(ctrl) {
            ctrl.cast.anexar()
            onDispose { }
        }
        LaunchedEffect(ctrl.cast.estado) { ctrl.aoMudarEstadoCast() }
        LaunchedEffect(ctrl.cast.transmitindo) { ctrl.retomarSeParou() }
    }

    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { if (saida == null) vm.indiceFoto(it) }
    }
    LaunchedEffect(atual.id) { controles = true; zoomado = false; menu = 0 }

    // Reflexos reativos ao vídeo: enquanto toca, 4 vezes por segundo uma amostra minúscula do quadro atual
    // atualiza as cores que iluminam o vidro (pausado, uma amostra basta)
    if (vm.reflexoPilula) {
        AnimarReflexos(luz)
        LaunchedEffect(luz, pager, dados.fotos) {
            snapshotFlow { Triple(pager.currentPage, pager.currentPageOffsetFraction, zoomado) }
                .collect { luz.mudou() }
        }
    }
    // Só há vidro para iluminar quando os controles estão na tela: com eles ocultos (ou em PiP) a amostragem
    // para. Ao voltarem, o efeito reinicia e a primeira amostra sai na hora, antes de a pílula aparecer.
    val vidroVisivel = vm.reflexoPilula && controles && !emPip
    LaunchedEffect(ctrl, ctrl?.pronto, ctrl?.tocando, atual.id, vidroVisivel, ciclo) {
        val c = ctrl ?: return@LaunchedEffect
        if (!vidroVisivel) return@LaunchedEffect
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (c.pronto) {
                val tv = c.textura
                if (tv != null && tv.isAvailable) {
                    val quadro = runCatching { tv.getBitmap(24, 14) }.getOrNull()
                    if (quadro != null) {
                        val cores = try {
                            withContext(Dispatchers.Default) { coresDaImagem(quadro) }
                        } finally {
                            quadro.recycle()
                        }
                        if (cores.dominante != Color.Unspecified) {
                            luz.vivas.clear()
                            luz.vivas[atual.id] = cores
                            luz.mudou()
                        }
                    }
                }
                if (!c.tocando) break
                delay(250)
            }
        }
    }

    // Os controles do vídeo somem sozinhos durante a reprodução
    LaunchedEffect(controles, ctrl?.tocando, ctrl?.pronto, menu, arrastandoSlider, vm.controlesMs) {
        if (ctrl != null && vm.controlesMs > 0 && controles && ctrl.tocando && ctrl.pronto && menu == 0 && !arrastandoSlider) {
            delay(vm.controlesMs.toLong())
            controles = false
        }
    }
    // Mensagens dos gestos: 500 ms no total (100 entrando + 300 parada + 100 saindo)
    LaunchedEffect(ctrl?.idMensagem) {
        if (ctrl?.mensagem != null) {
            delay(400)
            ctrl.limparMensagem()
        }
    }

    // ---------- barras do sistema acompanham os controles do vídeo ----------
    val barrasVisiveis = !ehVideo || controles || ctrl == null || !ctrl.pronto || ctrl.erro != null
    LaunchedEffect(barrasVisiveis) {
        val janela = activity?.window ?: return@LaunchedEffect
        val c = WindowCompat.getInsetsController(janela, janela.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (barrasVisiveis) c.show(WindowInsetsCompat.Type.systemBars()) else c.hide(WindowInsetsCompat.Type.systemBars())
    }

    // ---------- Picture-in-Picture e orientação ----------
    DisposableEffect(activity) {
        val ouvintePip = Consumer<PictureInPictureModeChangedInfo> { emPip = it.isInPictureInPictureMode }
        activity?.addOnPictureInPictureModeChangedListener(ouvintePip)
        onDispose {
            activity?.removeOnPictureInPictureModeChangedListener(ouvintePip)
            activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView).show(WindowInsetsCompat.Type.systemBars()) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    val entrarPip = controlesPip(activity, ctrl, dados.fotos, ativa, fechando) { destino ->
        scope.launch {
            if (!fechando && pager.settledPage == ativa) pager.scrollToPage(destino)
        }
    }
    // Prepara a sessão antes de perder visibilidade. No bloqueio, ON_STOP pode chegar
    // sem o app passar pelo PiP, e a tela pode ainda estar ligada em ON_PAUSE.
    fun manterAudio(c: ControleVideo): Boolean {
        if (fechando || c.cast.transmitindo || c.erro != null || !c.player.reproducaoSolicitada()) return false
        if (ReprodutorSegundoPlano.ativo && ReprodutorSegundoPlano.player === c.player) return true
        return ReprodutorSegundoPlano.iniciar(ctx, c.player, atual.name) { c.salvarAgora() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        ctrl?.let { manterAudio(it) }
    }
    // Também cobre a troca de vídeo dentro do PiP.
    LaunchedEffect(emPip, ctrl, ctrl?.reproduzir) {
        if (emPip && ctrl != null) manterAudio(ctrl)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (activity?.isInPictureInPictureMode != true) ReprodutorSegundoPlano.parar(ctx)
    }
    DisposableEffect(Unit) { onDispose { ReprodutorSegundoPlano.parar(ctx) } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        val c = ctrl ?: return@LifecycleEventEffect
        val bloqueada = !ctx.getSystemService(PowerManager::class.java).isInteractive ||
            ctx.getSystemService(KeyguardManager::class.java).isKeyguardLocked
        val pip = activity?.isInPictureInPictureMode == true
        val continuar = deveContinuarAudio(
            bloqueada, pip, c.player.reproducaoSolicitada(), fechando || c.cast.transmitindo || c.erro != null,
        )
        if (!continuar || !manterAudio(c)) {
            c.player.pause()
            ReprodutorSegundoPlano.parar(ctx)
        }
    }
    Voltar(
        ativo = !emPip && menu == 0,
        mover = movimento::preverVolta,
        cancelar = movimento::cancelar,
        confirmar = { fechar() },
    )

    // A galeria tem fundo preto: no tema claro os ícones da barra de status e de navegação seriam escuros e sumiriam.
    // Enquanto ela está aberta os ícones ficam claros; ao começar a fechar voltam ao padrão do tema.
    val temaEscuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
    DisposableEffect(activity) {
        val janela = activity?.window
        val c = janela?.let { WindowCompat.getInsetsController(it, it.decorView) }
        c?.isAppearanceLightStatusBars = false
        c?.isAppearanceLightNavigationBars = false
        onDispose {
            c?.isAppearanceLightStatusBars = !temaEscuro
            c?.isAppearanceLightNavigationBars = !temaEscuro
        }
    }
    LaunchedEffect(fechando) {
        if (fechando) {
            val janela = activity?.window ?: return@LaunchedEffect
            val c = WindowCompat.getInsetsController(janela, janela.decorView)
            c.isAppearanceLightStatusBars = !temaEscuro
            c.isAppearanceLightNavigationBars = !temaEscuro
        }
    }

    // Primeira vez que um vídeo abre: pede a permissão de notificações (Android 13+) para os controles em segundo plano
    val pedirNotificacao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(ehVideo) {
        if (ehVideo && Build.VERSION.SDK_INT >= 33 && !vm.pediuNotificacao &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            vm.marcarPediuNotificacao()
            pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val copiar: () -> Unit = {
        scope.launch {
            try {
                Toast.makeText(ctx, "Copiando…", Toast.LENGTH_SHORT).show()
                val uri = atual.uriLocal?.let(Uri::parse) ?: FileProvider.getUriForFile(
                    ctx, "${ctx.packageName}.fileprovider", vm.copiarParaCache(atual))
                val area = ctx.getSystemService(ClipboardManager::class.java)
                area.setPrimaryClip(ClipData.newUri(ctx.contentResolver, atual.name, uri))
                Toast.makeText(ctx, tr("Imagem copiada"), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(ctx, tr("Não foi possível copiar: %s", e.message), Toast.LENGTH_LONG).show()
            }
        }
    }
    val compartilhar: () -> Unit = { scope.launch { compartilharArquivo(ctx, vm, atual) } }

    CompositionLocalProvider(
        LocalVidro provides vidroLocal,
        LocalRolando provides pager.isScrollInProgress,
        LocalLuz provides (if (vm.reflexoPilula) luz else null),
        LocalLuzSoToolbars provides vm.reflexoSoToolbars,
    ) {
        BoxWithConstraints(
            Modifier.fillMaxSize().onPlaced { c ->
                val p = c.positionInRoot()
                luz.origemX = p.x; luz.origemY = p.y
            },
        ) {
            val h = constraints.maxHeight.toFloat()
            luz.largura = constraints.maxWidth.toFloat()
            luz.altura = h
            movimento.largura = constraints.maxWidth.coerceAtLeast(1).toFloat()
            movimento.altura = h.coerceAtLeast(1f)
            val drag = rememberDraggableState { delta -> movimento.mover(delta) }

            Box(
                Modifier.fillMaxSize()
                    .drawBehind { drawRect(Color.Black, alpha = movimento.fundo) }
                    // Observa a direção sem consumir o toque. O pager ainda decide o gesto horizontal.
                    .pointerInput(movimento) {
                        awaitEachGesture {
                            val toque = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            movimento.rastreador.resetTracking()
                            movimento.rastreador.addPosition(toque.uptimeMillis, toque.position)
                            movimento.pinca = false
                            movimento.lateral = 0f
                            do {
                                val evento = awaitPointerEvent(PointerEventPass.Initial)
                                if (evento.changes.count { it.pressed } > 1) movimento.pinca = true
                                val atualToque = evento.changes.firstOrNull { it.id == toque.id }
                                if (atualToque != null) {
                                    movimento.lateral = atualToque.position.x - toque.position.x
                                    movimento.rastreador.addPosition(atualToque.uptimeMillis, atualToque.position)
                                }
                            } while (evento.changes.any { it.pressed })
                        }
                    }
                    .draggable(
                        state = drag,
                        orientation = Orientation.Vertical,
                        enabled = !zoomado && ctrl?.turbo != true && !fechando,
                        onDragStarted = { movimento.iniciar() },
                        onDragStopped = { velocidadeDedo ->
                            if (!fechando) {
                                val vy = velocidadeDedo / movimento.altura
                                if (!movimento.pinca && !zoomado &&
                                    FisicaGaleria.fechar(movimento.distancia, vy, movimento.altura)
                                ) {
                                    fechar(vy, movimento.rastreador.calculateVelocity().x / movimento.largura)
                                } else {
                                    movimento.cancelar()
                                }
                            }
                        },
                    ),
            ) {
                Box(Modifier.fillMaxSize().fonteVidro()) {
                    HorizontalPager(
                        state = pager,
                        modifier = Modifier.fillMaxSize(),
                        beyondViewportPageCount = 1,
                        pageSpacing = 16.dp,
                        // Física de aceleração: a velocidade do dedo define até onde o álbum desliza e a mola assenta
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pager,
                            pagerSnapDistance = PagerSnapDistance.atMost(3),
                            decayAnimationSpec = rememberSplineBasedDecay(),
                            snapAnimationSpec = Animacoes.espec(mola(dampingRatio = 0.82f, stiffness = 260f), transicao(150)),
                        ),
                        userScrollEnabled = !zoomado && !fechando,
                        key = { dados.fotos[it].id },
                    ) { i ->
                        val f = dados.fotos[i]
                        // Só a página que volta à grade pode ficar sobre ela. Preserve o espaço
                        // das vizinhas para não deslocar a origem da transição.
                        if (fechando && f.id != idSaida) {
                            Spacer(Modifier.fillMaxSize())
                            return@HorizontalPager
                        }
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                // Entre foto e vídeo, a página se dissolve com blur enquanto o deslize acontece
                                val paginaAtual = pager.currentPage
                                val fracao = pager.currentPageOffsetFraction
                                val parceiro = if (i == paginaAtual) paginaAtual + (if (fracao > 0f) 1 else -1) else paginaAtual
                                val tipoDiferente = dados.fotos.getOrNull(parceiro)?.let { it.isVideo != f.isVideo } == true
                                if (!fechando && tipoDiferente && !Animacoes.sem) {
                                    val d = abs(i - paginaAtual - fracao).coerceIn(0f, 1f)
                                    alpha = 1f - d
                                    val raio = d * 16.dp.toPx()
                                    renderEffect = if (android.os.Build.VERSION.SDK_INT >= 31 && raio > 0.5f && Animacoes.normais) BlurEffect(raio, raio, TileMode.Decal) else null
                                } else {
                                    alpha = 1f
                                    renderEffect = null
                                }
                            },
                        ) {
                            if (f.isVideo) {
                                PaginaVideo(
                                    f = f,
                                    ctrl = if (i == ativa) ctrl else null,
                                    token = if (doAparelho) null else vm.token,
                                    compartilhar = f.id == idCompartilhado,
                                    movimento = movimento,
                                    st = st,
                                    av = av,
                                    aoZoom = { zoomado = it },
                                    aoTocar = { controles = !controles },
                                )
                            } else {
                                // As páginas vizinhas usam apenas a prévia. Só a página assentada resolve o original.
                                val fonte = if (i == ativa && f.uriLocal != null) FonteFoto(null) else if (i == ativa) {
                                    val conta = vm.contaAtual?.email
                                    var resolvida by remember(f.id, conta) { mutableStateOf<FonteFoto?>(null) }
                                    LaunchedEffect(f.id, conta, vm.versaoCache) {
                                        val local = withContext(Dispatchers.IO) { vm.arquivoLocal(f) }
                                        resolvida = FonteFoto(local)
                                    }
                                    resolvida
                                } else null
                                PaginaFoto(
                                    f = f,
                                    fonte = fonte,
                                    token = if (doAparelho) null else vm.token,
                                    ehAtual = i == ativa,
                                    compartilhar = f.id == idCompartilhado,
                                    movimento = movimento,
                                    st = st,
                                    av = av,
                                    aoZoom = { zoomado = it },
                                    aoTocar = { controles = !controles },
                                )
                            }
                        }
                    }
                }

                // ---------- interface das fotos ----------
                val chromeOk = !fechando && !emPip
                val mostrarFoto = controles && !ehVideo && chromeOk
                Dissolver(mostrarFoto, Modifier.align(Alignment.TopCenter), opacidade = { movimento.controles }) {
                    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
                        CirculoVidro(aoClicar = { fechar() }, modifier = Modifier.align(Alignment.CenterStart)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Voltar"), tint = Color.White)
                        }
                        NomeUmaLinha(
                            atual.name,
                            Modifier.align(Alignment.Center).padding(horizontal = 64.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            centralizar = true,
                        )
                    }
                }
                Dissolver(mostrarFoto, Modifier.align(Alignment.BottomCenter), opacidade = { movimento.controles }) {
                    PilulaVidro(Modifier.navigationBarsPadding().padding(bottom = 16.dp), toolbar = true) {
                        // GIFs não têm botão de copiar
                        if (!ehGif) BotaoVidro(Icons.Rounded.ContentCopy, tr("Copiar imagem"), copiar)
                        BotaoVidro(Icons.Rounded.Share, tr("Compartilhar"), compartilhar)
                        if (doAparelho) {
                            BotaoVidro(Icons.Rounded.CloudUpload, tr("Enviar ao Drive"), { vm.prepararEnvioLocal(listOf(atual)) })
                        } else {
                            BotaoVidro(
                                if (estadoAtual.noCache) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                if (estadoAtual.noCache) tr("Salvo no cache") else tr("Baixar"),
                                { vm.baixar(atual) },
                            )
                            BotaoVidro(
                                if (estadoAtual.favorito) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                if (estadoAtual.favorito) tr("Remover dos favoritos") else tr("Favoritar"),
                                { vm.alternarFavorito(atual) },
                                if (estadoAtual.favorito) Color(0xFFFFC107) else Color.White,
                            )
                            BotaoVidro(Icons.Rounded.Info, tr("Informações"), { vm.abrirDetalhes(atual) })
                            BotaoVidro(Icons.Rounded.Delete, tr("Mover para a lixeira"), { confirmarExclusao = true })
                        }
                    }
                }

                // ---------- interface dos vídeos ----------
                val c = ctrl ?: ultimoCtrl.value
                val mostrarVideo = ehVideo && ctrl != null && controles && ctrl.pronto && chromeOk &&
                    !ctrl.cast.transmitindo && ctrl.erro == null
                Dissolver(mostrarVideo, Modifier.fillMaxSize(), opacidade = { movimento.controles }) {
                    if (c != null) {
                        CirculoVidro(
                            aoClicar = { fechar() },
                            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp),
                        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Voltar"), tint = Color.White) }
                        NomeUmaLinha(
                            atual.name,
                            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(start = 72.dp, end = 72.dp, top = 24.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            centralizar = true,
                        )

                        Column(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CirculoVidro(aoClicar = { c.alternar() }) {
                                    Icon(
                                        if (c.tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        if (c.tocando) tr("Pausar") else tr("Reproduzir"),
                                        tint = Color.White,
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Slider(
                                        value = if (arrastandoSlider) posSlider else c.posicao.toFloat(),
                                        onValueChange = { arrastandoSlider = true; posSlider = it },
                                        onValueChangeFinished = { c.buscar(posSlider.toLong()); arrastandoSlider = false },
                                        valueRange = 0f..maxOf(1f, c.duracao.toFloat()),
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = Color.White,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                                        ),
                                    )
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tempo(if (arrastandoSlider) posSlider.toLong() else c.posicao), color = Color.White, style = MaterialTheme.typography.bodySmall)
                                        Text(tempo(c.duracao), color = Color.White, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                CirculoVidro(aoClicar = {
                                    paisagem = !paisagem
                                    activity?.requestedOrientation = if (paisagem) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                }) { Icon(Icons.Rounded.ScreenRotation, tr("Girar a tela"), tint = Color.White) }
                            }

                            Box(Modifier.fillMaxWidth()) {
                                PilulaVidro(Modifier.align(Alignment.Center), toolbar = true) {
                                    if (!doAparelho) BotaoVidro(
                                        if (estadoAtual.favorito) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        if (estadoAtual.favorito) tr("Remover dos favoritos") else tr("Favoritar"),
                                        { vm.alternarFavorito(atual) },
                                        if (estadoAtual.favorito) Color(0xFFFFC107) else Color.White,
                                    )
                                    BotaoVidro(Icons.Rounded.Share, tr("Compartilhar"), compartilhar)
                                    if (doAparelho) {
                                        BotaoVidro(Icons.Rounded.CloudUpload, tr("Enviar ao Drive"), { vm.prepararEnvioLocal(listOf(atual)) })
                                    } else BotaoVidro(
                                        if (estadoAtual.noCache) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                        if (estadoAtual.noCache) tr("Salvo no cache") else tr("Baixar"),
                                        { vm.baixar(atual) },
                                    )
                                    if (entrarPip != null) {
                                        BotaoVidro(Icons.Rounded.PictureInPictureAlt, "Picture-in-Picture", entrarPip)
                                    }
                                    if (!doAparelho) BotaoVidro(Icons.Rounded.Delete, tr("Mover para a lixeira"), { confirmarExclusao = true })
                                    // Três pontos: o menu em si é desenhado com blur mais abaixo
                                    BotaoVidro(Icons.Rounded.MoreVert, tr("Mais opções"), { menu = 1 })
                                }
                            }
                        }
                    }
                }

                // Menu com blur: velocidade, resolução, transmitir, legendas, informações e player externo
                MenuVidro(
                    aberto = menu != 0 && c != null,
                    aoFechar = { menu = 0 },
                    chave = menu,
                    aoVoltar = { menu = if (menu > 1) 1 else 0 },
                    modifier = Modifier.align(Alignment.BottomEnd).statusBarsPadding().navigationBarsPadding()
                        .padding(end = 16.dp, top = 12.dp, bottom = 130.dp),
                ) {
                    if (c != null) {
                        when (menu) {
                            1 -> {
                                ItemMenuVidro("Velocidade", { menu = 2 })
                                if (c.qualidades.size > 1) ItemMenuVidro(tr("Resolução"), { menu = 4 })
                                if (!doAparelho) ItemMenuVidro(tr("Transmitir para a TV"), {
                                    menu = 0
                                    if (activity is FragmentActivity) c.cast.escolherDispositivo(activity)
                                })
                                ItemMenuVidro("Legendas", { menu = 3 })
                                if (!doAparelho) ItemMenuVidro(tr("Informações"), { menu = 0; vm.abrirDetalhes(atual, c.extrasInfo()) })
                                ItemMenuVidro(tr("Abrir em outro player"), { menu = 0; abrirPlayerExterno(ctx, vm, atual) })
                            }
                            2 -> {
                                ItemMenuVidro(tr("Voltar"), { menu = 1 }, icone = Icons.AutoMirrored.Rounded.ArrowBack)
                                VELOCIDADES.forEach { v ->
                                    ItemMenuVidro("${v}x", { c.definirVelocidade(v); menu = 0 }, marcado = v == c.velocidade)
                                }
                            }
                            3 -> {
                                ItemMenuVidro(tr("Voltar"), { menu = 1 }, icone = Icons.AutoMirrored.Rounded.ArrowBack)
                                ItemMenuVidro(tr("Sem legenda"), { c.escolherLegenda(null); menu = 0 }, marcado = c.faixas.none { it.grupo.isSelected })
                                c.faixas.forEach { fx ->
                                    ItemMenuVidro(fx.rotulo, { c.escolherLegenda(fx); menu = 0 }, marcado = fx.grupo.isSelected)
                                }
                            }
                            4 -> {
                                ItemMenuVidro(tr("Voltar"), { menu = 1 }, icone = Icons.AutoMirrored.Rounded.ArrowBack)
                                ItemMenuVidro(tr("Automática"), { c.escolherQualidade(null); menu = 0 }, marcado = c.qualidadeAutomatica)
                                c.qualidades.forEach { q ->
                                    ItemMenuVidro(
                                        q.rotulo,
                                        { c.escolherQualidade(q); menu = 0 },
                                        marcado = !c.qualidadeAutomatica && q === c.qualidadeAtual,
                                    )
                                }
                            }
                        }
                    }
                }

                // Legenda do vídeo
                if (ctrl != null && ctrl.legendaTexto.isNotBlank() && !emPip) {
                    Text(
                        ctrl.legendaTexto,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                            .padding(bottom = if (mostrarVideo) 170.dp else 32.dp, start = 24.dp, end = 24.dp)
                            .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }

                // Mensagem curta dos gestos (+ 10 segundos, - 10 segundos, Velocidade 2x)
                val msg = ctrl?.mensagem
                var ultimaMsg by remember { mutableStateOf("") }
                LaunchedEffect(msg) { if (msg != null) ultimaMsg = msg }
                AnimatedVisibility(
                    visible = msg != null && !emPip,
                    enter = Animacoes.entrada(fadeIn(transicao(100))),
                    exit = Animacoes.saida(fadeOut(transicao(100))),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp),
                ) {
                    Text(
                        msg ?: ultimaMsg,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                // Ícone de carregamento sempre que o vídeo estiver carregando (inclusive ao reencher o buffer)
                if (ctrl != null && (ctrl.carregando || !ctrl.pronto) && ctrl.erro == null) {
                    key(atual.id) { ProgressoGaleria(Modifier.align(Alignment.Center)) }
                    if (chromeOk && entrarPip != null && !mostrarVideo) {
                        CirculoVidro(
                            aoClicar = entrarPip,
                            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
                        ) { Icon(Icons.Rounded.PictureInPictureAlt, "Picture-in-Picture", tint = Color.White) }
                    }
                }
                ctrl?.erro?.let { msgErro ->
                    Column(
                        Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(tr("Não foi possível reproduzir este vídeo."), color = Color.White, textAlign = TextAlign.Center)
                        Text(
                            msgErro, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                        )
                        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { ctrl.tentarNovamente() }) { Text(tr("Tentar de novo")) }
                            if (!doAparelho && !ctrl.convertida) TextButton(onClick = { ctrl.tentarConvertida() }) { Text(tr("Versão convertida")) }
                        }
                        TextButton(onClick = { abrirPlayerExterno(ctx, vm, atual) }) { Text(tr("Abrir em outro player")) }
                        if (!doAparelho) TextButton(onClick = { scope.launch { abrirComOutroApp(ctx, vm, atual) } }) { Text(tr("Baixar e abrir em outro app")) }
                    }
                }

                if (ctrl != null && ctrl.cast.transmitindo) {
                    TelaTransmissao(ctrl.cast, onVoltar = { fechar() })
                }
            }
        }
    }

    if (confirmarExclusao) {
        DialogoPreditivo(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text(tr("Mover para a lixeira?")) },
            text = { Text(tr("“%s” vai para a lixeira do Drive. Dá para restaurar depois.", atual.name)) },
            confirmButton = {
                TextButton(onClick = { confirmarExclusao = false; vm.excluirDaGaleria(atual) }) { Text(tr("Mover")) }
            },
            dismissButton = { TextButton(onClick = { confirmarExclusao = false }) { Text(tr("Cancelar")) } },
        )
    }
}

/** Foco do zoom: novo deslocamento para o ponto tocado ficar parado na tela ao ir da escala [s0] para [s1] (> 1). */
private fun deslocamentoParaFoco(foco: Offset, d0: Offset, s0: Float, s1: Float, w: Float, h: Float): Offset {
    val p = foco - Offset(w / 2f, h / 2f)
    val bruto = p - (p - d0) * (s1 / s0)
    val lx = w * (s1 - 1f) / 2f
    val ly = h * (s1 - 1f) / 2f
    return Offset(bruto.x.coerceIn(-lx, lx), bruto.y.coerceIn(-ly, ly))
}

/**
 * Pinça e arrasto de uma mídia. O zoom acontece em volta do ponto entre os dedos. Dá para afastar a mídia
 * abaixo do tamanho normal (zoom out, até 0,6x); ao soltar, [aoSoltar] devolve ao tamanho certo.
 */
private suspend fun AwaitPointerEventScope.tratarPinca(
    w: Float,
    h: Float,
    maximo: Float,
    escala: () -> Float,
    deslocamento: () -> Offset,
    aplicar: (Float, Offset) -> Unit,
    aoMudarZoom: (Boolean) -> Unit,
    aoSoltar: () -> Unit,
) {
    awaitFirstDown(requireUnconsumed = false)
    // com zoom, um dedo só vira arrasto depois de passar do limiar de toque: um toque leve (com a mão tremendo
    // um pouco) continua sendo toque e mostra/esconde os controles
    var movido = false
    var percorrido = 0f
    do {
        val evento = awaitPointerEvent()
        val toques = evento.changes.count { it.pressed }
        if (!movido && toques >= 2) movido = true
        if (!movido && toques == 1 && escala() > 1f) {
            percorrido += evento.calculatePan().getDistance()
            if (percorrido > viewConfiguration.touchSlop) movido = true
        }
        if (movido) {
            val zoom = evento.calculateZoom()
            val pan = evento.calculatePan()
            val centroide = evento.calculateCentroid(useCurrent = true)
            val s0 = escala()
            val nova = (s0 * zoom).coerceIn(0.6f, maximo)
            val novoDesloc = if (nova <= 1f) {
                Offset.Zero
            } else {
                val centro = Offset(w / 2f, h / 2f)
                val p = (if (centroide.isSpecified) centroide else centro) - centro
                val d = (p - (p - deslocamento()) * (nova / s0)) + pan
                val lx = w * (nova - 1f) / 2f
                val ly = h * (nova - 1f) / 2f
                Offset(d.x.coerceIn(-lx, lx), d.y.coerceIn(-ly, ly))
            }
            aplicar(nova, novoDesloc)
            aoMudarZoom(nova > 1f)
            evento.changes.forEach { if (it.positionChanged()) it.consume() }
        }
    } while (evento.changes.any { it.pressed })
    aoSoltar()
}

/** Não parear páginas novas com as miniaturas que ainda estão saindo.
 * Depois da abertura, a página em repouso pode preparar a próxima volta. */
internal fun midiaCompartilhada(
    inicial: String, atual: String, abrindo: Boolean, deslizando: Boolean,
    interrompida: Boolean, saida: String?,
): String? = when {
    saida != null -> saida
    deslizando -> null
    abrindo && (interrompida || atual != inicial) -> null
    else -> atual
}

private data class FonteFoto(val local: java.io.File?)

// A moldura muda de proporção durante a transição. Preencha o recorte da grade
// quando a proporção final for conhecida e preserve a mídia inteira até lá.
private fun escalaDaMidia(razao: Float?): ContentScale =
    if (razao != null && razao > 0f) ContentScale.Crop else ContentScale.Fit

/** Evita um único lampejo do indicador sem atrasar a reprodução ou o botão de PiP. */
@Composable
private fun ProgressoGaleria(modifier: Modifier) {
    var visivel by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(250)
        visivel = true
    }
    AnimatedVisibility(
        visible = visivel, modifier = modifier,
        enter = Animacoes.entrada(fadeIn(transicao(100))), exit = androidx.compose.animation.ExitTransition.None,
    ) { CircularProgressIndicator(color = Color.White) }
}

/** A mídia real já desenha por baixo. Desvanecer só a camada de cima evita um quadro escuro.
 * Também funciona quando o original vem da memória antes de terminar a abertura. */
@Composable
internal fun DissolverPrevia(pronta: Boolean, conteudo: @Composable () -> Unit) {
    val alfa = remember { Animatable(1f) }
    val terminou by remember { derivedStateOf { alfa.value <= 0f } }
    LaunchedEffect(pronta, Animacoes.modo) {
        if (!pronta) alfa.snapTo(1f)
        else alfa.animateTo(0f, Animacoes.espec(transicao(210), transicao(115)))
    }
    if (!pronta || (!terminou && !Animacoes.sem)) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (pronta) alfa.value else 1f }) {
            conteudo()
        }
    }
}

@Composable
private fun PreviaGaleria(
    f: DriveFile,
    token: String?,
    escalaMidia: ContentScale,
    pronta: Boolean,
    desfocar: Boolean,
    aoCarregar: (Drawable) -> Unit = {},
) {
    val ctx = LocalContext.current
    val soCache = LocalMiniaturasSoCache.current
    if (f.thumbnailLink == null && f.uriLocal == null) return
    var exibida by remember(f.id) { mutableStateOf(false) }
    // Uma miniatura que chegou depois do original nunca deve cobri-lo.
    if (pronta && !exibida) return
    DissolverPrevia(pronta) {
        val pedido = remember(f, token, soCache) {
            if (f.uriLocal != null) return@remember pedidoMiniaturaLocal(ctx, f)
            val chave = "miniatura-thumb-${f.id}-${f.modifiedTime}"
            ImageRequest.Builder(ctx)
                .data(f.thumbnailLink)
                .apply { if (token != null) addHeader("Authorization", "Bearer $token") }
                .size(480, 480)
                .diskCacheKey(chave).memoryCacheKey(chave)
                .networkCachePolicy(if (soCache) CachePolicy.DISABLED else CachePolicy.ENABLED)
                .build()
        }
        val intensidade by animateFloatAsState(
            if (desfocar) 1f else 0f, Animacoes.espec(transicao(150), transicao(90)), label = "blurPrevia",
        )
        AsyncImage(pedido, f.name, Modifier.fillMaxSize().blurPrevia { intensidade }, contentScale = escalaMidia,
            onSuccess = {
                exibida = true
                if (!pronta) aoCarregar(it.result.drawable)
            })
    }
}

/**
 * Uma foto (ou GIF/imagem animada): zoom com pinça (também para menos de 1x, voltando ao soltar) ou toque duplo
 * no ponto tocado, e toque para a interface. Segurar a foto por um instante a leva para outro app (arrastar e soltar).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PaginaFoto(
    f: DriveFile,
    fonte: FonteFoto?,
    token: String?,
    ehAtual: Boolean,
    compartilhar: Boolean,
    movimento: MovimentoGaleria,
    st: SharedTransitionScope,
    av: AnimatedVisibilityScope,
    aoZoom: (Boolean) -> Unit,
    aoTocar: () -> Unit,
) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val vibrar = LocalVibrar.current
    val escopo = rememberCoroutineScope()
    var escala by remember { mutableFloatStateOf(1f) }
    var deslocamento by remember { mutableStateOf(Offset.Zero) }
    var proporcao by remember { mutableStateOf<Float?>(null) }
    val gerarGif = LocalAnimarGifs.current && LocalQualidade.current.gifs > 0
    val carregada = remember { arrayOfNulls<Drawable>(1) }
    val animacaoZoom = remember { arrayOfNulls<Job>(1) }

    if (!ehAtual) LaunchedEffect(f.id) { carregada[0] = null }
    val origem = if (compartilhar) Modifier.midiaBounds("foto-${f.id}", st, av, miniatura = false) else Modifier
    // formato real da mídia: a miniatura já carregada na lista (ou a imagem original, se ainda não houver)
    val razao = ProporcoesMidia.obter(f.id) ?: proporcao
    val escalaMidia = escalaDaMidia(razao)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        // caixa com a proporção da mídia, centralizada: é ela que cresce da miniatura (recorte quadrado) até o formato original
        val caixa = if (razao != null && razao > 0f) {
            val largo = maxWidth / maxHeight > razao
            Modifier.size(if (largo) maxHeight * razao else maxWidth, if (largo) maxHeight else maxWidth / razao)
        } else {
            Modifier.fillMaxSize()
        }

        /** Anima até [alvo]; com [foco], o ponto tocado fica parado ao ampliar. Voltar a 1x centraliza a foto. */
        fun animarZoom(alvo: Float, foco: Offset?) {
            animacaoZoom[0]?.cancel()
            animacaoZoom[0] = escopo.launch {
                val inicio = escala
                val inicioDesloc = deslocamento
                val fim = if (alvo <= 1f) Offset.Zero
                else if (foco != null) deslocamentoParaFoco(foco, inicioDesloc, inicio, alvo, w, h)
                else inicioDesloc
                animate(0f, 1f, animationSpec = Animacoes.espec(mola(dampingRatio = 0.9f, stiffness = 260f), transicao(150))) { t, _ ->
                    escala = inicio + (alvo - inicio) * t
                    deslocamento = inicioDesloc + (fim - inicioDesloc) * t
                }
                if (ehAtual) aoZoom(alvo > 1f)
            }
        }

        fun arrastar() {
            val cor = CoresMidia.obter(f.id)?.toArgb() ?: android.graphics.Color.DKGRAY
            iniciarArrasto(view, f, miniaturaPequena(carregada[0]), cor, vibrar)
        }

        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(w, h) {
                        awaitEachGesture {
                            tratarPinca(
                                w, h, 6f,
                                escala = { escala },
                                deslocamento = { deslocamento },
                                aplicar = { e, d -> animacaoZoom[0]?.cancel(); escala = e; deslocamento = d },
                                aoMudarZoom = { if (ehAtual) aoZoom(it) },
                                aoSoltar = {
                                    if (escala < 1f) {
                                        animarZoom(1f, null) // zoom out elástico: volta ao tamanho normal
                                    } else if (escala <= 1.02f) {
                                        escala = 1f
                                        deslocamento = Offset.Zero
                                        if (ehAtual) aoZoom(false)
                                    }
                                },
                            )
                        }
                    }
                    .pointerInput(w, h) {
                        detectTapGestures(
                            onTap = { aoTocar() },
                            // toque duplo: amplia no ponto tocado; com a foto ampliada, volta ao tamanho normal
                            onDoubleTap = { toque -> animarZoom(if (escala > 1.05f) 1f else 2.5f, toque) },
                            onLongPress = { arrastar() },
                        )
                    }
                    .graphicsLayer {
                        scaleX = escala
                        scaleY = escala
                        translationX = deslocamento.x
                        translationY = deslocamento.y
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    caixa.then(origem)
                        .let { movimento.aplicar(it, compartilhar) },
                ) {
                    var pronta by remember(f.id, fonte) { mutableStateOf(false) }
                    var falhou by remember(f.id, fonte) { mutableStateOf(false) }
                    if (fonte != null) {
                        // Não troca a resolução de uma foto já aberta em resposta aos próprios quadros de zoom.
                        val ladoAlvo = LocalQualidade.current.ladoFoto
                        val ladoFoto = remember(f.id) { ladoAlvo }
                        val chave = "foto-${f.id}-${f.modifiedTime}"
                        val original = remember(ctx, chave, fonte.local, token, ladoFoto) {
                            ImageRequest.Builder(ctx)
                                .data(f.uriLocal?.let(Uri::parse) ?: fonte.local ?: "https://www.googleapis.com/drive/v3/files/${f.id}?alt=media")
                                .apply {
                                    if (f.uriLocal == null && fonte.local == null) {
                                        diskCacheKey(chave)
                                        if (token != null) addHeader("Authorization", "Bearer $token")
                                    }
                                }
                                .size(ladoFoto, ladoFoto)
                                .scale(coil.size.Scale.FIT)
                                .emLoop()
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = original, contentDescription = f.name,
                            modifier = Modifier.fillMaxSize(), contentScale = escalaMidia,
                            onSuccess = { s ->
                                pronta = true
                                carregada[0] = s.result.drawable
                                val tam = s.painter.intrinsicSize
                                if (tam.isSpecified && tam.width > 0f && tam.height > 0f) proporcao = tam.width / tam.height
                                if (f.mimeType == "image/gif" && f.uriLocal == null && fonte.local == null && gerarGif) {
                                    GifLeve.agendar(ctx, f.id, f.modifiedTime, chave)
                                }
                            },
                            onError = { falhou = true },
                        )
                    }
                    PreviaGaleria(f, token, escalaMidia, pronta, desfocar = ehAtual && !falhou) {
                        carregada[0] = it
                    }
                    if (ehAtual && !pronta && !falhou) {
                        ProgressoGaleria(Modifier.align(Alignment.Center).size(32.dp))
                    }
                }
            }
        }
    }
}

/**
 * Página de um vídeo: miniatura até o player ficar pronto; só o vídeo ativo tem player e gestos.
 * Segurar: velocidade turbo; continuar segurando por mais um instante leva o vídeo para outro app (arrastar e soltar).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PaginaVideo(
    f: DriveFile,
    ctrl: ControleVideo?,
    token: String?,
    compartilhar: Boolean,
    movimento: MovimentoGaleria,
    st: SharedTransitionScope,
    av: AnimatedVisibilityScope,
    aoZoom: (Boolean) -> Unit,
    aoTocar: () -> Unit,
) {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var escala by remember { mutableFloatStateOf(1f) }
    var deslocamento by remember { mutableStateOf(Offset.Zero) }
    val animacaoZoom = remember { arrayOfNulls<Job>(1) }

    val origem = if (compartilhar) Modifier.midiaBounds("video-${f.id}", st, av, miniatura = false) else Modifier
    val razao = ctrl?.takeIf { it.pronto }?.proporcao ?: ProporcoesMidia.obter(f.id)
    val escalaMidia = escalaDaMidia(razao)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val caixa = if (razao != null && razao > 0f) {
            val largo = maxWidth / maxHeight > razao
            Modifier.size(if (largo) maxHeight * razao else maxWidth, if (largo) maxHeight else maxWidth / razao)
        } else {
            Modifier.fillMaxSize()
        }

        fun animarZoom(alvo: Float, foco: Offset?) {
            animacaoZoom[0]?.cancel()
            animacaoZoom[0] = escopo.launch {
                val inicio = escala
                val inicioDesloc = deslocamento
                val fim = if (alvo <= 1f) Offset.Zero
                else if (foco != null) deslocamentoParaFoco(foco, inicioDesloc, inicio, alvo, w, h)
                else inicioDesloc
                animate(0f, 1f, animationSpec = Animacoes.espec(mola(dampingRatio = 0.9f, stiffness = 260f), transicao(150))) { t, _ ->
                    escala = inicio + (alvo - inicio) * t
                    deslocamento = inicioDesloc + (fim - inicioDesloc) * t
                }
                aoZoom(alvo > 1f)
            }
        }

        val gestos = if (ctrl == null) {
            Modifier.pointerInput(Unit) { detectTapGestures(onTap = { aoTocar() }) }
        } else {
            Modifier
                // pinça: zoom no vídeo em volta dos dedos (e arrastar quando ampliado); abaixo de 1x volta ao soltar
                .pointerInput(ctrl, w, h) {
                    awaitEachGesture {
                        tratarPinca(
                            w, h, 4f,
                            escala = { escala },
                            deslocamento = { deslocamento },
                            aplicar = { e, d -> animacaoZoom[0]?.cancel(); escala = e; deslocamento = d },
                            aoMudarZoom = { aoZoom(it) },
                            aoSoltar = {
                                if (escala < 1f) {
                                    animarZoom(1f, null)
                                } else if (escala <= 1.02f) {
                                    escala = 1f
                                    deslocamento = Offset.Zero
                                    aoZoom(false)
                                }
                            },
                        )
                    }
                }
                // toque: interface; segurar: turbo (vídeos não são copiados nem arrastados para outros apps, só fotos);
                // toque duplo: laterais ±salto e centro amplia no ponto tocado ou volta ao normal
                .pointerInput(ctrl, w, h) {
                    detectTapGestures(
                        onPress = {
                            tryAwaitRelease()
                            ctrl.desligarTurbo()
                        },
                        onLongPress = { ctrl.ligarTurbo() },
                        onDoubleTap = { toque ->
                            val terco = size.width / 3f
                            when {
                                toque.x < terco -> ctrl.pular(-1)
                                toque.x > 2 * terco -> ctrl.pular(1)
                                else -> animarZoom(if (escala > 1.05f) 1f else 2f, toque)
                            }
                        },
                        onTap = { aoTocar() },
                    )
                }
        }
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize().then(gestos).graphicsLayer {
                    scaleX = escala
                    scaleY = escala
                    translationX = deslocamento.x
                    translationY = deslocamento.y
                },
                contentAlignment = Alignment.Center,
            ) {
              Box(
                caixa.then(origem)
                    .let { movimento.aplicar(it, compartilhar) },
                contentAlignment = Alignment.Center,
              ) {
                if (ctrl != null) {
                    key(ctrl) {
                        // O vídeo COBRE a moldura (recorte central, igual à miniatura): em pé encosta nas laterais,
                        // deitado encosta no topo e na base. O tamanho é calculado na medição (layout) e não numa
                        // subcomposição (BoxWithConstraints), que durante a animação ficaria presa ao tamanho final.
                        AndroidView(
                            factory = { c -> TextureView(c).also { tv -> ctrl.player.setVideoTextureView(tv); ctrl.textura = tv } },
                            modifier = Modifier.fillMaxSize().layout { medido, restricoes ->
                                val w = restricoes.maxWidth
                                val h = restricoes.maxHeight
                                val v = ctrl.proporcao
                                val cobre = h <= 0 || w.toFloat() / h > v
                                val lv = if (cobre) w else (h * v).roundToInt()
                                val av = if (cobre) (w / v).roundToInt() else h
                                val p = medido.measure(Constraints.fixed(lv.coerceAtLeast(1), av.coerceAtLeast(1)))
                                layout(w, h) { p.place((w - lv) / 2, (h - av) / 2) }
                            },
                        )
                    }
                }
                // O primeiro quadro, e não o estado de buffer, libera a dissolução da prévia.
                PreviaGaleria(f, token, escalaMidia, pronta = ctrl?.primeiroQuadro == true,
                    desfocar = ctrl != null && ctrl.erro == null)
              }
            }
        }
    }
}

/** Tela mostrada enquanto o vídeo toca na TV: controles remotos e botão para parar. */
@Composable
private fun TelaTransmissao(cast: CastControle, onVoltar: () -> Unit) {
    var arrastando by remember { mutableStateOf(false) }
    var posSlider by remember { mutableFloatStateOf(0f) }
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } }, // impede toques de chegarem ao player escondido
    ) {
        CirculoVidro(aoClicar = onVoltar, modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Voltar"), tint = Color.White)
        }
        Column(
            Modifier.align(Alignment.Center).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(Icons.Rounded.Cast, null, tint = Color.White, modifier = Modifier.size(48.dp))
            Text(
                tr("Transmitindo para ") + cast.dispositivo.ifEmpty { "a TV" },
                color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
            )
            Slider(
                value = if (arrastando) posSlider else cast.posicao.toFloat(),
                onValueChange = { arrastando = true; posSlider = it },
                onValueChangeFinished = { cast.buscar(posSlider.toLong()); arrastando = false },
                valueRange = 0f..maxOf(1f, cast.duracao.toFloat()),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tempo(if (arrastando) posSlider.toLong() else cast.posicao), color = Color.White, style = MaterialTheme.typography.bodySmall)
                Text(tempo(cast.duracao), color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { cast.pular(-10_000L) }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.Replay10, tr("Voltar 10 segundos"), tint = Color.White, modifier = Modifier.size(36.dp))
                }
                IconButton(
                    onClick = { cast.alternar() },
                    modifier = Modifier.size(72.dp).background(Color.White.copy(alpha = 0.15f), CircleShape),
                ) {
                    Icon(
                        if (cast.tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (cast.tocando) tr("Pausar") else tr("Reproduzir"),
                        tint = Color.White, modifier = Modifier.size(44.dp),
                    )
                }
                IconButton(onClick = { cast.pular(10_000L) }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.Forward10, tr("Avançar 10 segundos"), tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }
            TextButton(onClick = { cast.parar(encerrarSessao = true) }) { Text(tr("Parar transmissão")) }
        }
    }
}
