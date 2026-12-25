package com.nekodrive.app.ui

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation

val LocalQualidade = compositionLocalOf { QualidadeVisual.equilibrada }
val LocalRolando = compositionLocalOf { false }

internal fun prazoPorFrequencia(hz: Float): Long =
    (1_000_000_000.0 / (if (hz.isFinite() && hz > 0f) hz else 60f)).toLong()

/** Observa apenas quadros que o Android já desenhou. Não solicita novos quadros em repouso. */
@Composable
fun qualidadeAtual(preferencia: PreferenciaVisual): QualidadeVisual {
    val context = LocalContext.current
    val view = LocalView.current
    val nivel = remember(context) { NivelAparelho.atual(context).ordinal }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val automatico = preferencia.perfil == Perfil.AUTOMATICO
    var penalidade by remember(automatico) { mutableIntStateOf(0) }
    var economia by remember(automatico) { mutableStateOf(false) }
    var quente by remember(automatico) { mutableStateOf(false) }
    if (automatico && nivel > 0) {
        LaunchedEffect(context, ciclo, view) {
            val energia = context.getSystemService(PowerManager::class.java)
            val janela = (context as? Activity)?.window ?: return@LaunchedEffect
            ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val avaliador = AvaliadorQuadros(nivel)
                penalidade = 0
                economia = energia.isPowerSaveMode
                quente = energia.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
                val termico = PowerManager.OnThermalStatusChangedListener {
                    quente = it >= PowerManager.THERMAL_STATUS_MODERATE
                }
                val bateria = object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        economia = energia.isPowerSaveMode
                    }
                }
                val display = view.display
                val thread = HandlerThread("NekoDrive-Quadros").apply { start() }
                val quadros = Window.OnFrameMetricsAvailableListener { _, metricas, _ ->
                    if (metricas.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 0L) {
                        val prazo = if (Build.VERSION.SDK_INT >= 31) {
                            metricas.getMetric(FrameMetrics.DEADLINE)
                        } else {
                            prazoPorFrequencia(display?.refreshRate ?: 60f)
                        }
                        if (avaliador.registrar(metricas.getMetric(FrameMetrics.TOTAL_DURATION), prazo)) {
                            penalidade = avaliador.penalidade
                        }
                    }
                }
                ContextCompat.registerReceiver(context, bateria, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED)
                energia.addThermalStatusListener(termico)
                janela.addOnFrameMetricsAvailableListener(quadros, Handler(thread.looper))
                try {
                    awaitCancellation()
                } finally {
                    janela.removeOnFrameMetricsAvailableListener(quadros)
                    thread.quitSafely()
                    energia.removeThermalStatusListener(termico)
                    context.unregisterReceiver(bateria)
                }
            }
        }
    }
    return preferencia.resolver(nivel, penalidade, economia || quente)
}
