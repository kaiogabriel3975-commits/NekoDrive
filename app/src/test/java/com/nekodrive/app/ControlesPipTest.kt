package com.nekodrive.app

import com.nekodrive.app.data.drive.DriveFile
import com.nekodrive.app.ui.galeria.VizinhosPip
import com.nekodrive.app.ui.galeria.entradaAutomaticaPip
import com.nekodrive.app.ui.galeria.videosVizinhos
import org.junit.Assert.*
import org.junit.Test

class ControlesPipTest {
    private val lista = listOf("image/jpeg", "video/mp4", "image/gif", "image/png", "video/webm", "video/mp4", "image/jpeg")
        .mapIndexed { i, tipo -> DriveFile(i.toString(), "item", tipo, null, null, null) }

    @Test fun pulaImagensNosDoisSentidos() {
        assertEquals(VizinhosPip(1, 5), videosVizinhos(lista, 4))
        assertEquals(VizinhosPip(null, 4), videosVizinhos(lista, 1))
        assertEquals(VizinhosPip(4, null), videosVizinhos(lista, 5))
    }

    @Test fun unicoVideoNaoReinicia() {
        assertEquals(VizinhosPip(null, null), videosVizinhos(lista.take(4), 1))
    }

    @Test fun entraDuranteCargaMasRespeitaPausaEFim() {
        assertTrue(entradaAutomaticaPip(tocando = false, carregando = true, reproduzir = true))
        assertTrue(entradaAutomaticaPip(tocando = true, carregando = false, reproduzir = true))
        assertFalse(entradaAutomaticaPip(tocando = false, carregando = true, reproduzir = false))
        assertFalse(entradaAutomaticaPip(tocando = false, carregando = false, reproduzir = false))
    }
}
