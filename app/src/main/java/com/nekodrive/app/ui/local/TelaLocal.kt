package com.nekodrive.app.ui.local

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.nekodrive.app.data.drive.DriveFile
import com.nekodrive.app.data.tr
import com.nekodrive.app.ui.DialogoPreditivo
import com.nekodrive.app.ui.PreviaVolta
import com.nekodrive.app.ui.drive.*
import com.nekodrive.app.ui.fonteVidro
import com.nekodrive.app.ui.galeria.tempo

@Composable
internal fun DestinoLocal(vm: DriveViewModel, entrar: () -> Unit) {
    val conta = vm.contaAtual
    val arquivos = vm.envioLocal
    if (conta == null) {
        DialogoPreditivo(
            onDismissRequest = vm::cancelarDestinoLocal,
            title = { Text(tr("Enviar ao Drive")) },
            text = { Text(tr("Entre em uma conta para escolher a pasta de destino.")) },
            confirmButton = { TextButton(onClick = entrar) { Text(tr("Entrar")) } },
            dismissButton = { TextButton(onClick = vm::cancelarDestinoLocal) { Text(tr("Cancelar")) } },
        )
    } else key(conta.email, arquivos) {
        val item = arquivos.singleOrNull()?.name ?: tr("%s arquivos", arquivos.size)
        PastaDestino(vm, "$item\n${conta.email}", tr("Enviar aqui"), emptySet(),
            vm::cancelarDestinoLocal) { id, _ ->
            if (vm.contaAtual?.email == conta.email) vm.confirmarEnvioLocal(id)
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun TelaLocal(
    vm: DriveViewModel, st: SharedTransitionScope, av: AnimatedVisibilityScope,
    padding: PaddingValues, ativa: Boolean,
) {
    val biblioteca: BibliotecaLocal = viewModel()
    val ctx = LocalContext.current
    val permissoes = remember { permissoesLocais(Build.VERSION.SDK_INT) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    var solicitado by rememberSaveable { mutableStateOf(false) }
    fun solicitar() {
        solicitado = true
        pedir.launch(permissoes)
    }
    LifecycleResumeEffect(ativa) {
        if (ativa) biblioteca.atualizar()
        onPauseOrDispose { biblioteca.parar() }
    }
    val pasta = biblioteca.aberta
    val colecao = biblioteca.colecao
    val pastas = biblioteca.agrupar && pasta == null
    val midias = if (pasta != null) colecao.pastas[pasta].orEmpty() else colecao.todos
    val chave = pasta?.chave ?: if (pastas) "local:pastas" else "local:todas"
    var selecao by remember(chave) { mutableStateOf(emptySet<String>()) }
    fun selecionar(f: DriveFile) {
        selecao = if (f.id in selecao) selecao - f.id else selecao + f.id
    }
    LaunchedEffect(colecao) {
        if (selecao.isNotEmpty()) selecao = midias.mapNotNullTo(mutableSetOf()) { it.id.takeIf(selecao::contains) }
    }
    val previa = remember { PreviaVolta() }
    fun voltar() {
        if (selecao.isNotEmpty()) selecao = emptySet() else biblioteca.aberta = null
    }
    previa.observar(ativa && vm.visualizador == null && (pasta != null || selecao.isNotEmpty()), ::voltar)
    val cor = MaterialTheme.colorScheme
    val parcial = biblioteca.acesso.isNotEmpty() && !biblioteca.acesso.containsAll(permissoes.take(2))
    Column(Modifier.fillMaxSize().fonteVidro().padding(top = padding.calculateTopPadding())) {
        if (biblioteca.acesso.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 30.dp).padding(bottom = padding.calculateBottomPadding()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.PermMedia, null, Modifier.size(48.dp), tint = cor.primary)
                Text(tr("Mídias do aparelho"), Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.titleLarge)
                Text(tr("Escolha quais fotos e vídeos o NekoDrive pode mostrar. O envio ao Drive é manual."),
                    textAlign = TextAlign.Center, color = cor.onSurfaceVariant)
                Button(onClick = ::solicitar, modifier = Modifier.padding(top = 16.dp)) { Text(tr("Permitir acesso")) }
                if (solicitado) TextButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }) { Text(tr("Abrir ajustes do app")) }
            }
            return@Column
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selecao.isNotEmpty() || pasta != null) {
                IconButton(onClick = ::voltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Voltar")) }
                Text(if (selecao.isEmpty()) pasta?.nome.orEmpty() else tr("%s selecionados", selecao.size),
                    Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                if (selecao.isNotEmpty()) IconButton(onClick = {
                    vm.prepararEnvioLocal(midias.filter { it.id in selecao })
                    selecao = emptySet()
                }) { Icon(Icons.Rounded.CloudUpload, tr("Enviar ao Drive")) }
            } else {
                FilterChip(selected = pastas, onClick = { biblioteca.modo(true) }, label = { Text(tr("Pastas")) })
                FilterChip(selected = !pastas, onClick = { biblioteca.modo(false) }, label = { Text(tr("Todas as mídias")) })
                Spacer(Modifier.weight(1f))
                if (parcial) IconButton(onClick = ::solicitar) {
                    Icon(Icons.Rounded.AddPhotoAlternate, tr("Escolher mais mídias"))
                }
            }
        }
        vm.operacao?.let { msg ->
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(msg, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = vm::cancelarOperacao) { Text(tr("Cancelar")) }
            }
        }
        if (biblioteca.falhou || midias.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (biblioteca.carregando) CircularProgressIndicator() else {
                    Text(if (biblioteca.falhou) tr("Não foi possível ler as mídias.") else tr("Nenhuma mídia disponível."))
                    TextButton(onClick = { biblioteca.atualizar() }) { Text(tr("Atualizar")) }
                }
            }
        } else {
            val estado = vm.estadoGrade(chave)
            val forma = RoundedCornerShape(14.dp)
            LazyVerticalGrid(
                columns = if (pastas) GridCells.Adaptive(148.dp) else celulasGrade(vm.colunas, vm.tamanhoMiniatura),
                state = estado, modifier = previa.aplicar(Modifier.fillMaxSize()),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(12.dp, 4.dp, 12.dp, padding.calculateBottomPadding() + 12.dp),
            ) {
                if (pastas) items(colecao.albuns, key = { it.chave }) { album ->
                    val arquivos = colecao.pastas.getValue(album)
                    Box(Modifier.fillMaxWidth().aspectRatio(1.12f).clip(forma).background(cor.surfaceVariant)
                        .clickable { biblioteca.aberta = album }) {
                        CapaLocal(arquivos.first())
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .8f))))
                            .padding(start = 12.dp, top = 32.dp, end = 8.dp, bottom = 10.dp)) {
                            Text(album.nome, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall)
                            Text(arquivos.size.toString(), color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else items(midias, key = { it.id }) { f ->
                    val marcada = f.id in selecao
                    val id = if (f.isVideo) "video-${f.id}" else "foto-${f.id}"
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(forma).background(cor.surfaceVariant)
                        .then(if (marcada) Modifier.border(3.dp, cor.primary, forma) else Modifier)
                        .combinedClickable(onLongClick = { selecionar(f) }, onClick = {
                            if (selecao.isNotEmpty()) selecionar(f) else vm.abrirFoto(f, midias, chave)
                        })) {
                        Box(Modifier.fillMaxSize().midiaBounds(id, st, av, miniatura = true)) { CapaLocal(f) }
                        if (f.isVideo) Row(Modifier.align(Alignment.BottomStart).padding(6.dp)
                            .background(Color.Black.copy(alpha = .65f), RoundedCornerShape(8.dp)).padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp), tint = Color.White)
                            if (f.duracaoLocal > 0) Text(tempo(f.duracaoLocal), color = Color.White,
                                style = MaterialTheme.typography.labelSmall)
                        }
                        if (marcada) Icon(Icons.Rounded.CheckCircle, tr("Selecionado"),
                            Modifier.align(Alignment.TopEnd).padding(7.dp), tint = cor.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CapaLocal(f: DriveFile) {
    val ctx = LocalContext.current
    val pedido = remember(ctx, f.id, f.modifiedTime) { pedidoMiniaturaLocal(ctx, f) }
    AsyncImage(pedido, f.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
        onSuccess = { ProporcoesMidia.guardar(f.id, it.result.drawable) })
}
