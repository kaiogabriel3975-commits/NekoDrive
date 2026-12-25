package com.nekodrive.app.ui.galeria

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.content.ContextCompat
import com.nekodrive.app.data.drive.DriveFile
import com.nekodrive.app.data.tr
import kotlin.math.roundToInt

internal data class VizinhosPip(val anterior: Int?, val proximo: Int?)

internal fun videosVizinhos(lista: List<DriveFile>, indice: Int) = VizinhosPip(
    (indice - 1 downTo 0).firstOrNull { lista[it].isVideo },
    (indice + 1 until lista.size).firstOrNull { lista[it].isVideo },
)

internal fun entradaAutomaticaPip(tocando: Boolean, carregando: Boolean, reproduzir: Boolean) =
    tocando || (carregando && reproduzir)

private enum class Comando(val icone: Int, val nome: String) {
    ANTERIOR(android.R.drawable.ic_media_previous, "Vídeo anterior"),
    TOCAR(android.R.drawable.ic_media_play, "Reproduzir"),
    PAUSAR(android.R.drawable.ic_media_pause, "Pausar"),
    PROXIMO(android.R.drawable.ic_media_next, "Próximo vídeo");

    fun acao(ctx: Context) = "${ctx.packageName}.pip.$name"

    fun botao(ctx: Context, habilitado: Boolean): RemoteAction {
        val intent = Intent(acao(ctx)).setPackage(ctx.packageName)
        val pendente = PendingIntent.getBroadcast(ctx, ordinal, intent, PendingIntent.FLAG_IMMUTABLE)
        val titulo = tr(nome)
        return RemoteAction(Icon.createWithResource(ctx, icone), titulo, titulo, pendente).apply {
            isEnabled = habilitado
        }
    }
}

internal fun parametrosPip(auto: Boolean) = PictureInPictureParams.Builder().apply {
    if (Build.VERSION.SDK_INT >= 31) setAutoEnterEnabled(auto)
}

private fun semPip() = parametrosPip(false).setActions(emptyList()).build()

/** O Android 11 avisa que o usuário saiu antes de pausar a Activity. */
@Composable
internal fun pipAoSair(activity: ComponentActivity, auto: Boolean, params: PictureInPictureParams) {
    if (Build.VERSION.SDK_INT >= 31) return
    val atuais by rememberUpdatedState(params)
    DisposableEffect(activity, auto) {
        val ouvinte = Runnable {
            if (!activity.isFinishing && !activity.isDestroyed && !activity.isInPictureInPictureMode) {
                runCatching { activity.enterPictureInPictureMode(atuais) }
            }
        }
        if (auto) activity.addOnUserLeaveHintListener(ouvinte)
        onDispose { if (auto) activity.removeOnUserLeaveHintListener(ouvinte) }
    }
}

/** O mesmo conjunto de ações vale para o botão e para a saída pelo gesto de início. */
@Composable
internal fun controlesPip(
    activity: ComponentActivity?,
    ctrl: ControleVideo?,
    lista: List<DriveFile>,
    indice: Int,
    fechando: Boolean,
    navegar: (Int) -> Unit,
): (() -> Unit)? {
    if (activity == null || !activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return null
    val video = ctrl?.takeUnless { fechando || it.cast.transmitindo }
    val vizinhos = remember(lista, indice) { videosVizinhos(lista, indice) }
    val executar by rememberUpdatedState<(Comando) -> Unit> { comando ->
        if (activity.isInPictureInPictureMode && video != null) {
            when (comando) {
                Comando.ANTERIOR -> vizinhos.anterior?.let(navegar)
                Comando.PROXIMO -> vizinhos.proximo?.let(navegar)
                Comando.PAUSAR -> video.player.pause()
                Comando.TOCAR -> if (!video.reproduzir) video.alternar()
            }
        }
    }
    DisposableEffect(activity) {
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                Comando.entries.firstOrNull { it.acao(context) == intent.action }?.let(executar)
            }
        }
        val filtro = IntentFilter().apply { Comando.entries.forEach { addAction(it.acao(activity)) } }
        ContextCompat.registerReceiver(activity, receptor, filtro, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            activity.unregisterReceiver(receptor)
            activity.setPictureInPictureParams(semPip())
        }
    }
    val arquivo = lista[indice]
    val proporcao = if (video != null && !video.pronto && arquivo.alturaVideo > 0 && arquivo.larguraVideo > 0)
        arquivo.larguraVideo.toFloat() / arquivo.alturaVideo else video?.proporcao ?: 16f / 9f
    val razao = (proporcao * 1000).roundToInt().coerceIn(420, 2380)
    val reproduzir = video?.reproduzir == true
    val erro = video?.erro != null
    val auto = video != null && !erro && entradaAutomaticaPip(video.tocando, video.carregando, reproduzir)
    val params = remember(activity, video, razao, vizinhos, reproduzir, erro, auto, tr("Reproduzir")) {
        if (video == null) semPip() else parametrosPip(auto)
            .setAspectRatio(Rational(razao, 1000))
            .setActions(listOf(
                Comando.ANTERIOR.botao(activity, vizinhos.anterior != null),
                (if (reproduzir) Comando.PAUSAR else Comando.TOCAR).botao(activity, !erro),
                Comando.PROXIMO.botao(activity, vizinhos.proximo != null),
            )).build()
    }
    pipAoSair(activity, auto, params)
    LaunchedEffect(activity, params) { activity.setPictureInPictureParams(params) }
    if (video == null || erro) return null
    return {
        if (!runCatching { activity.enterPictureInPictureMode(params) }.getOrDefault(false)) {
            Toast.makeText(activity, tr("Picture-in-Picture indisponível"), Toast.LENGTH_SHORT).show()
        }
    }
}
