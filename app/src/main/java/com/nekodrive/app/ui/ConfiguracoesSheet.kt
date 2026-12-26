package com.nekodrive.app.ui

import com.nekodrive.app.data.tr
import com.nekodrive.app.data.I18n
import com.nekodrive.app.ui.theme.paletas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.nekodrive.app.ui.DialogoPreditivo
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nekodrive.app.ui.drive.DriveViewModel
import com.nekodrive.app.ui.drive.formatarTamanho
import kotlin.math.roundToInt
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.nekodrive.app.diagnostico.AppLogger

@Composable
private fun CorTema(vm: DriveViewModel) {
    val escuro = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(tr("Cor do tema"), style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = paletas.none { it.id == vm.corTema },
                onClick = { vm.definirCorTema(0) },
                label = { Text(if (android.os.Build.VERSION.SDK_INT >= 31) tr("Sistema") else tr("Padrão")) },
            )
            paletas.forEach { paleta ->
                FilterChip(
                    selected = vm.corTema == paleta.id,
                    onClick = { vm.definirCorTema(paleta.id) },
                    label = { Text(tr(paleta.nome)) },
                    leadingIcon = {
                        Box(Modifier.size(16.dp).background(if (escuro) paleta.escuro else paleta.claro, CircleShape))
                    },
                )
            }
        }
    }
}

@Composable
private fun VelocidadeAnimacoes(vm: DriveViewModel) {
    val titulo = tr("Velocidade das animações")
    val ativa = vm.animacoes != 2
    var valor by remember(Velocidade.decimos) { mutableFloatStateOf(Velocidade.decimos.toFloat()) }
    fun rotulo(n: Int): String {
        val decimal = if (I18n.emIngles) "." else ","
        return if (n == 10) "1×" else "${n / 10}$decimal${n % 10}×"
    }
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(rotulo(valor.roundToInt()), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = valor,
            onValueChange = { valor = it },
            onValueChangeFinished = { vm.definirVelocidadeAnimacoes(valor.roundToInt()) },
            enabled = ativa,
            valueRange = Velocidade.MIN.toFloat()..Velocidade.MAX.toFloat(),
            steps = Velocidade.MAX - Velocidade.MIN - 1,
            modifier = Modifier.semantics { contentDescription = titulo },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(Velocidade.MIN, Velocidade.NORMAL, Velocidade.MAX).forEach {
                Text(rotulo(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Secao(titulo: String) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
}

@Composable
private fun LinhaSwitch(titulo: String, descricao: String?, marcado: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            if (descricao != null) {
                Text(descricao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = marcado, onCheckedChange = aoMudar)
    }
}

/** Título e uma fileira de opções (só uma fica marcada). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> LinhaOpcoes(
    titulo: String,
    opcoes: List<Pair<String, T>>,
    atual: T,
    descricao: String? = null,
    aoEscolher: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.bodyLarge)
        if (descricao != null) {
            Text(descricao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opcoes.forEach { (rotulo, valor) ->
                FilterChip(selected = valor == atual, onClick = { aoEscolher(valor) }, label = { Text(rotulo) })
            }
        }
    }
}

@Composable
private fun Desempenho(p: PreferenciaVisual, mudar: (PreferenciaVisual) -> Unit) {
    val qualidade = LocalQualidade.current
    Secao(tr("Desempenho"))
    LinhaOpcoes(
        tr("Perfil deste aparelho"),
        listOf(
            tr("Automático") to Perfil.AUTOMATICO, tr("Econômico") to Perfil.ECONOMICO,
            tr("Equilibrado") to Perfil.EQUILIBRADO, tr("Alta qualidade") to Perfil.ALTA,
            tr("Personalizado") to Perfil.PERSONALIZADO,
        ),
        p.perfil,
        if (p.perfil == Perfil.AUTOMATICO) tr("Adapta os efeitos e as imagens à fluidez, à temperatura e à economia de bateria.") else null,
    ) { mudar(p.copy(perfil = it)) }
    if (p.perfil == Perfil.PERSONALIZADO) {
        LinhaOpcoes(tr("Resolução do blur"), listOf(25, 50, 75, 100).map { "$it%" to it }, p.escala) { mudar(p.copy(escala = it)) }
        LinhaOpcoes(tr("Atualização dos reflexos"), listOf(15, 30, 60).map { "$it FPS" to it }, p.fps) { mudar(p.copy(fps = it)) }
        LinhaOpcoes(tr("GIFs simultâneos"), listOf(0, 1, 2, 3, 4, 6).map { it.toString() to it }, p.gifs) { mudar(p.copy(gifs = it)) }
        LinhaOpcoes(tr("Decodificações simultâneas"), (1..4).map { it.toString() to it }, p.decodificacoes) { mudar(p.copy(decodificacoes = it)) }
    } else {
        Text(
            tr("Blur a %s%% · Reflexos até %s FPS · Até %s GIFs", qualidade.escala, qualidade.reflexosFps, qualidade.gifs),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Configurações como tela própria (destino da toolbar). [padding] deixa o conteúdo livre do cabeçalho e da toolbar. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConfiguracoesTela(vm: DriveViewModel, padding: PaddingValues, onContas: () -> Unit) {
    var limite by remember { mutableFloatStateOf(vm.limiteGb.toFloat()) }
    var estadoExportacao by remember { mutableStateOf<String?>(null) }
    var confirmarLimpeza by remember { mutableStateOf(false) }
    var configGoogle by remember { mutableStateOf(false) }
    var sobreAutor by remember { mutableStateOf(false) }
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var usado by remember(vm) { mutableLongStateOf(0L) }
    LaunchedEffect(vm, vm.versaoCache) {
        usado = withContext(Dispatchers.IO) { vm.tamanhoCache() }
    }

    if (confirmarLimpeza) {
        DialogoPreditivo(
            onDismissRequest = { confirmarLimpeza = false },
            title = { Text(tr("Limpar o cache?")) },
            text = { Text(tr("Apaga as fotos e os vídeos guardados neste aparelho, inclusive os que você baixou para ver sem internet.")) },
            confirmButton = { TextButton(onClick = { confirmarLimpeza = false; vm.limparCache() }) { Text(tr("Limpar")) } },
            dismissButton = { TextButton(onClick = { confirmarLimpeza = false }) { Text(tr("Cancelar")) } },
        )
    }

    if (configGoogle) ConfigurarGoogleDialog(onFechar = { configGoogle = false }, onSalvo = { configGoogle = false })
    if (sobreAutor) SobreAutorDialog(onFechar = { sobreAutor = false })

    // Mesmo elástico dos menus, sem disparar atualização ao puxar.
    val rebote = remember(escopo) { Rebote(escopo, Float.MAX_VALUE) { } }
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        Column(
            // fonteVidro: o conteúdo que rola por baixo da toolbar e do cabeçalho é o que o blur desfoca
            Modifier.fillMaxSize().nestedScroll(rebote)
                .graphicsLayer { translationY = rebote.deslocamento }
                .fonteVidro().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = padding.calculateTopPadding() + 12.dp, bottom = padding.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(tr("Configurações"), style = MaterialTheme.typography.titleLarge)

            Desempenho(vm.preferenciaVisual, vm::definirDesempenho)
            Secao(tr("Aparência"))
            LinhaOpcoes(tr("Tema"), listOf(tr("Sistema") to 0, tr("Claro") to 1, tr("Escuro") to 2), vm.tema) { vm.definirTema(it) }
            CorTema(vm)
            // o nome da opção e os nomes dos idiomas ficam nos dois idiomas, para quem escolheu o errado conseguir voltar
            LinhaOpcoes("Idioma / Language", listOf(tr("Automático") to 0, "Português" to 1, "English" to 2), vm.idioma) { vm.definirIdioma(it) }
            LinhaSwitch(tr("Tela inicial em grade"), if (vm.grade) tr("Grade de miniaturas") else tr("Lista com detalhes"), vm.grade) { vm.alternarModo() }
            LinhaOpcoes(tr("Tamanho das miniaturas"), listOf(tr("Médias") to 1, tr("Grandes") to 2), vm.tamanhoMiniatura) {
                vm.definirTamanhoMiniatura(it)
            }
            LinhaOpcoes(
                tr("Colunas da grade"),
                listOf(tr("Automático") to 0, "2" to 2, "3" to 3, "4" to 4),
                vm.colunas,
                descricao = tr("Automático usa o tamanho das miniaturas; um número fixo ignora esse tamanho na grade"),
            ) { vm.definirColunas(it) }
            LinhaSwitch(tr("Nomes na grade"), tr("Mostra o nome de fotos e vídeos. Pastas e outros arquivos sempre mostram"), vm.mostrarNomes) {
                vm.definirMostrarNomes(it)
            }
            LinhaSwitch(tr("Pastas sempre primeiro"), tr("Desligado, pastas e arquivos se misturam na ordenação"), vm.pastasPrimeiro) {
                vm.definirPastasPrimeiro(it)
            }
            LinhaSwitch(tr("Animar GIFs nas miniaturas"), tr("Ao parar de rolar, anima GIFs pequenos ou com prévia local. Desligado, usa a prévia estática."), vm.animarGifs) {
                vm.definirAnimarGifs(it)
            }
            LinhaSwitch(tr("Efeito de vidro (blur)"), tr("Desligue se o app ficar pesado em algum aparelho"), vm.vidroAtivo) { vm.definirVidro(it) }
            if (vm.vidroAtivo) {
                LinhaOpcoes(tr("Intensidade do blur"), listOf(tr("Baixa") to 0, tr("Média") to 1, tr("Alta") to 2), vm.blurIntensidade) {
                    vm.definirBlurIntensidade(it)
                }
            }
            LinhaSwitch(tr("Reflexos de luz"), tr("O vidro é iluminado pela mídia que está por perto, na cor dela"), vm.reflexoPilula) {
                vm.definirReflexoPilula(it)
            }
            if (vm.reflexoPilula) {
                LinhaSwitch(
                    tr("Luz só nas toolbars"),
                    tr("Ligado: só na pílula da galeria, na do player de vídeo, na toolbar principal e na busca. ") +
                        tr("Desligado: em todas as peças de vidro com reflexo"),
                    vm.reflexoSoToolbars,
                ) { vm.definirReflexoSoToolbars(it) }
            }
            LinhaOpcoes(
                tr("Fundo dos cards de mídia"),
                listOf(tr("Cor da mídia") to 0, tr("Sem cores") to 1, tr("Miniatura desfocada") to 2),
                vm.fundoCard,
                descricao = when (vm.fundoCard) {
                    1 -> tr("Cards neutros, sem a cor da mídia")
                    2 -> tr("A miniatura invertida na vertical, com blur forte e escurecida")
                    else -> tr("O card pega a cor que mais aparece na mídia")
                },
            ) { vm.definirFundoCard(it) }

            Secao(tr("Animações e toque"))
            LinhaOpcoes(
                tr("Animações"),
                listOf(tr("Normais") to 0, tr("Leves") to 1, tr("Sem animações") to 2),
                vm.animacoes,
                descricao = when (vm.animacoes) {
                    1 -> tr("Transições curtas, sem inclinação nem desfoque de dissolução. Reflexos limitados a 20 FPS.")
                    2 -> tr("Tudo acontece na hora, sem transições (os nomes longos também param de rolar)")
                    else -> tr("Todas as animações, como foram desenhadas")
                },
            ) { vm.definirAnimacoes(it) }
            VelocidadeAnimacoes(vm)
            LinhaSwitch(tr("Vibração ao tocar"), tr("Ao segurar um item e ao arrastar uma foto"), vm.vibrar) { vm.definirVibrar(it) }
            LinhaOpcoes(
                tr("Pausa ao fechar uma mídia"),
                listOf(tr("Nenhuma") to 0, tr("Curta") to 100, tr("Longa") to 200),
                vm.esperaFecharMs,
            ) { vm.definirEsperaFechar(it) }

            Secao(tr("Rede"))
            LinhaSwitch(
                tr("Miniaturas só no Wi-Fi"),
                tr("Nos dados móveis aparecem só as miniaturas já guardadas no aparelho"),
                vm.miniaturasSoWifi,
            ) { vm.definirMiniaturasSoWifi(it) }

            Secao(tr("Player de vídeo"))
            LinhaSwitch(tr("Repetir ao terminar"), tr("O vídeo recomeça sozinho do início"), vm.repetirVideo) { vm.definirRepetirVideo(it) }
            LinhaSwitch(tr("Continuar de onde parou"), tr("Retoma o vídeo na posição em que você saiu"), vm.retomarVideo) { vm.definirRetomarVideo(it) }
            LinhaOpcoes(tr("Toque duplo nas laterais pula"), listOf("5 s" to 5, "10 s" to 10, "15 s" to 15, "30 s" to 30), vm.saltoSeg) {
                vm.definirSaltoSeg(it)
            }
            LinhaOpcoes(tr("Velocidade ao segurar o dedo"), listOf("1,5x" to 1.5f, "2x" to 2f, "3x" to 3f), vm.velocidadeTurbo) {
                vm.definirTurbo(it)
            }
            LinhaOpcoes(
                tr("Resolução máxima no Wi-Fi"),
                listOf(tr("Máxima") to 4320, "1080p" to 1080, "720p" to 720, "480p" to 480),
                vm.resWifi,
            ) { vm.definirResWifi(it) }
            LinhaOpcoes(
                tr("Resolução máxima nos dados móveis"),
                listOf("720p" to 720, "540p" to 540, "360p" to 360, "240p" to 240),
                vm.resMovel,
            ) { vm.definirResMovel(it) }
            LinhaOpcoes(
                tr("Esconder os controles após"),
                listOf("2 s" to 2000, "3,5 s" to 3500, "5 s" to 5000, tr("Nunca") to 0),
                vm.controlesMs,
            ) { vm.definirControlesMs(it) }

            Secao(tr("Conta"))
            TextButton(onClick = onContas) { Text(tr("Gerenciar contas")) }
            TextButton(onClick = { configGoogle = true }) { Text(tr("ID do cliente do Google")) }

            Secao(tr("Cache de vídeos e fotos"))
            Text(
                tr("Em uso: %s de %s GB. ", formatarTamanho(usado) ?: "0 B", limite.roundToInt()) +
                    tr("Ao passar do limite, o que foi usado há mais tempo é apagado primeiro."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = limite,
                onValueChange = { limite = it },
                onValueChangeFinished = { vm.definirLimiteGb(limite.roundToInt()) },
                valueRange = 1f..50f,
                steps = 48,
            )
            Button(onClick = { confirmarLimpeza = true }, enabled = !vm.limpandoCache) {
                Text(if (vm.limpandoCache) "Limpando…" else tr("Limpar cache"))
            }

            Secao(tr("Diagnóstico"))
            Text(
                tr("Exporta os eventos registrados pelo NekoDrive e detalhes de falhas do aplicativo para a pasta Downloads."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    estadoExportacao = tr("Exportando logs…")
                    escopo.launch {
                        estadoExportacao = withContext(Dispatchers.IO) {
                            runCatching { AppLogger.exportToDownloads(contexto) }
                                .fold(
                                    onSuccess = { tr("Logs salvos em Downloads/%s", it) },
                                    onFailure = { tr("Falha ao exportar: %s", it.localizedMessage ?: tr("erro desconhecido")) },
                                )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(tr("Exportar logs de funcionamento")) }
            estadoExportacao?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Secao(tr("Sobre"))
            TextButton(onClick = { sobreAutor = true }) { Text(tr("Sobre o autor")) }
        }
    }
}
