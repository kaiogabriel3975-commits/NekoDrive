package com.nekodrive.app

import android.Manifest
import com.nekodrive.app.data.drive.DriveFile
import com.nekodrive.app.ui.local.*
import org.junit.Assert.*
import org.junit.Test

class BibliotecaLocalTest {
    private fun registro(volume: String, caminho: String, data: Long, tipo: String = "video/mp4"): RegistroLocal {
        val uri = "content://media/$volume/$data"
        val f = DriveFile("local:$uri", "exemplo", tipo, 1, null, null, uriLocal = uri)
        return RegistroLocal(PastaLocal(volume, caminho), f, data)
    }

    @Test fun mesmaPastaAgrupaFotosEVideosSemMisturarVolumesOuCaminhos() {
        val video = registro("interno", "DCIM/Camera/", 1)
        val foto = registro("interno", "DCIM/Camera/", 4, "image/jpeg")
        val cartao = registro("cartao", "DCIM/Camera/", 2)
        val outra = registro("interno", "Fotos/Camera/", 3)
        val c = ColecaoLocal(listOf(video, foto, cartao, outra))
        assertEquals(3, c.albuns.size)
        assertEquals(listOf(foto.arquivo, video.arquivo), c.pastas[video.pasta])
        assertEquals("Camera", video.pasta.nome)
        assertEquals(listOf(foto, outra, cartao, video).map { it.arquivo }, c.todos)
        assertTrue(c.pastas.values.all { it.isNotEmpty() })
        assertEquals(3, c.albuns.map { it.chave }.distinct().size)
        assertTrue(ColecaoLocal(emptyList()).albuns.isEmpty())
    }

    @Test fun acessoLimitadoAsMidiasEmCadaVersao() {
        for (api in 30..32) assertEquals(listOf(Manifest.permission.READ_EXTERNAL_STORAGE), permissoesLocais(api).toList())
        val midias = listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        assertEquals(midias, permissoesLocais(33).toList())
        for (api in 34..36) assertEquals(midias + Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED, permissoesLocais(api).toList())
    }
}
