package com.nekodrive.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Operada na thread principal. Só os dois pedidos em execução ganham corrotinas. */
internal class FilaDownloads(private val escopo: CoroutineScope) {
    private class Pedido(val executar: suspend () -> Unit, val finalizar: () -> Unit)
    private val aguardando = linkedMapOf<String, Pedido>()
    private val ativos = mutableMapOf<String, Job>()

    fun contem(id: String) = id in aguardando || id in ativos

    fun adicionar(id: String, finalizar: () -> Unit, executar: suspend () -> Unit) {
        if (contem(id)) return
        aguardando[id] = Pedido(executar, finalizar)
        iniciar()
    }

    private fun iniciar() {
        while (ativos.size < 2 && aguardando.isNotEmpty()) {
            val id = aguardando.keys.first()
            val pedido = aguardando.remove(id) ?: continue
            val job = escopo.launch(start = CoroutineStart.LAZY) { pedido.executar() }
            ativos[id] = job
            job.invokeOnCompletion {
                ativos.remove(id)
                pedido.finalizar()
                iniciar()
            }
            job.start()
        }
    }

    fun cancelar(id: String) {
        aguardando.remove(id)?.finalizar()
        ativos[id]?.cancel()
    }

    fun cancelarConta(email: String) {
        (aguardando.keys + ativos.keys).filter { it.startsWith("$email|") }.forEach(::cancelar)
    }
}
