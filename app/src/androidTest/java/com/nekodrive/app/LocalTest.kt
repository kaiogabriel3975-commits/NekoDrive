package com.nekodrive.app

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.nekodrive.app.data.tr
import com.nekodrive.app.ui.galeria.DissolverPrevia
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@SdkSuppress(minSdkVersion = 30, maxSdkVersion = 30)
class LocalTest {
    @get:Rule val tela = createAndroidComposeRule<MainActivity>()

    private fun aguardar(alvo: SemanticsMatcher): SemanticsNodeInteraction {
        tela.waitUntil(15_000) { tela.onAllNodes(alvo).fetchSemanticsNodes().isNotEmpty() }
        return tela.onNode(alvo)
    }

    @Test fun configuracoesRebatemNasDuasExtremidades() {
        aguardar(hasContentDescription(tr("Config"))).performClick()
        val titulo = aguardar(hasText(tr("Configurações")))
        fun verificar(item: SemanticsNodeInteraction, sentido: Int) {
            tela.waitForIdle()
            fun topo() = item.fetchSemanticsNode().boundsInRoot.top
            val origem = topo()
            tela.mainClock.autoAdvance = false
            try {
                tela.onRoot().performTouchInput {
                    swipe(center, center + Offset(0f, sentido * height * 0.22f), 240L)
                }
                tela.mainClock.advanceTimeBy(32)
                assertTrue("Sem rebote em $sentido", (topo() - origem) * sentido > 10f)
            } finally {
                tela.mainClock.autoAdvance = true
            }
            tela.waitForIdle()
            assertTrue("Não voltou à origem", kotlin.math.abs(topo() - origem) < 2f)
        }
        verificar(titulo, 1)
        val fim = tela.onNodeWithText(tr("Sobre o autor"))
        fim.performScrollTo()
        tela.onRoot().performTouchInput { swipeUp() }
        verificar(fim, -1)
    }

    @Test fun previaSaiSemQuadroVazioQuandoAMidiaJaEstaPronta() {
        val pronta = mutableStateOf(false)
        tela.runOnUiThread {
            tela.activity.setContent {
                Box(Modifier.size(80.dp).testTag("midia").background(Color.Blue)) {
                    DissolverPrevia(pronta.value) { Box(Modifier.fillMaxSize().background(Color.Red)) }
                }
            }
        }
        fun cor() = tela.onNodeWithTag("midia").captureToImage().toPixelMap()[20, 20]
        assertTrue(cor().red > 0.95f)
        tela.mainClock.autoAdvance = false
        try {
            tela.runOnIdle { pronta.value = true }
            tela.mainClock.advanceTimeBy(112)
            val meio = cor()
            assertTrue("Transição sem mistura: $meio", meio.red > 0.05f && meio.blue > 0.05f)
            assertTrue("Fundo apareceu: $meio", meio.red + meio.blue > 0.95f)
            tela.mainClock.advanceTimeBy(300)
            assertTrue(cor().blue > 0.95f)
        } finally {
            tela.mainClock.autoAdvance = true
        }
    }

    @Test fun deslizesRapidosDuranteAbertura() = comFotosColoridas { inicial ->
        val nome = inicial.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].first()
        tela.mainClock.autoAdvance = false
        inicial.performClick()
        tela.mainClock.advanceTimeBy(240)
        repeat(2) {
            tela.onRoot().performTouchInput { swipeLeft(durationMillis = 110) }
            tela.mainClock.advanceTimeBy(48)
            // Cada foto é um quadrado de uma cor só. No meio da tela, cada coluna
            // pertence à mesma página do topo à base, mesmo entre dois deslizes.
            val imagem = tela.onRoot().captureToImage().toPixelMap()
            for (k in 1..9) {
                val x = imagem.width * k / 10
                val a = imagem[x, imagem.height / 2 - imagem.width / 4]
                val b = imagem[x, imagem.height / 2 + imagem.width / 4]
                val diferenca = kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) +
                    kotlin.math.abs(a.blue - b.blue)
                assertTrue("Sobreposição em x=$x: $a / $b", diferenca < 0.4f)
            }
        }
        tela.mainClock.autoAdvance = true
        aguardar(hasContentDescription(tr("Enviar ao Drive"))).assertIsDisplayed()
        tela.onNodeWithText(nome).assertDoesNotExist()
        tela.onNodeWithContentDescription(tr("Voltar")).performClick()
    }

    @Test fun voltarDuranteDeslizeLento() = verificarVolta(420L, 0.38f)

    @Test fun voltarDuranteDeslizeRapido() = verificarVolta(110L, 0.64f)

    private fun verificarVolta(duracao: Long, distancia: Float) = comFotosColoridas { inicial ->
        inicial.performClick()
        aguardar(hasContentDescription(tr("Enviar ao Drive"))).assertIsDisplayed()
        tela.waitForIdle()
        tela.mainClock.autoAdvance = false
        tela.onRoot().performTouchInput {
            swipe(Offset(width * 0.9f, center.y), Offset(width * (0.9f - distancia), center.y), duracao)
        }
        tela.mainClock.advanceTimeByFrame()

        // Os dois lados têm cores puras diferentes. A cor sob o centro deve voltar à
        // grade, mesmo se a inércia fosse levar o pager para outra página.
        fun diferenca(a: Color, b: Color) = kotlin.math.abs(a.red - b.red) +
            kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue)
        val antes = tela.onRoot().captureToImage().toPixelMap()
        val y = antes.height / 2
        val esquerda = antes[antes.width / 10, y]
        val direita = antes[antes.width * 9 / 10, y]
        val alvo = antes[antes.width / 2, y]
        val vizinha = if (distancia < 0.5f) direita else esquerda
        assertTrue("Deslize incompleto: $esquerda / $alvo / $direita",
            diferenca(alvo, vizinha) > 0.7f && listOf(alvo, vizinha).all { maxOf(it.red, it.green, it.blue) > 0.8f })

        tela.runOnUiThread { tela.activity.onBackPressedDispatcher.onBackPressed() }
        tela.mainClock.advanceTimeBy(48)
        val durante = tela.onRoot().captureToImage().toPixelMap()
        val faixa = (1..19).map { durante[durante.width * it / 20, y] }
        assertTrue("Mídia da volta desapareceu: $alvo", faixa.any { diferenca(it, alvo) < 0.3f })
        assertTrue("Vizinha sobre a grade: $vizinha", faixa.none { diferenca(it, vizinha) < 0.3f })
        tela.mainClock.autoAdvance = true
    }

    private fun comFotosColoridas(verificar: (SemanticsNodeInteraction) -> Unit) {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        inst.uiAutomation.grantRuntimePermission(ctx.packageName, Manifest.permission.READ_EXTERNAL_STORAGE)
        val resolver = ctx.contentResolver
        val pasta = "Giro" + System.nanoTime()
        val criadas = mutableListOf<android.net.Uri>()
        try {
            val cores = listOf(0xff0000, 0x00ff00, 0x0000ff, 0xff00ff, 0x00ffff, 0xffff00)
            cores.forEachIndexed { i, cor ->
                val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "giro-$i.jpg")
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/$pasta/")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }))
                criadas.add(uri)
                checkNotNull(resolver.openOutputStream(uri)).use { out ->
                    val foto = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                    foto.eraseColor(cor or android.graphics.Color.BLACK)
                    check(foto.compress(Bitmap.CompressFormat.JPEG, 95, out))
                }
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            }
            aguardar(hasContentDescription("Local")).performClick()
            aguardar(hasText(tr("Pastas"))).performClick()
            aguardar(hasText(pasta)).performClick()
            val fotos = hasContentDescription("giro-", substring = true)
            tela.waitUntil(15_000) { tela.onAllNodes(fotos).fetchSemanticsNodes().size >= 3 }
            val inicial = tela.onAllNodes(fotos)[0]
            verificar(inicial)
            tela.waitUntil(15_000) { tela.onAllNodes(fotos).fetchSemanticsNodes().size >= 3 }
            tela.onNodeWithContentDescription(tr("Enviar ao Drive")).assertDoesNotExist()
        } finally {
            tela.mainClock.autoAdvance = true
            criadas.forEach { resolver.delete(it, null, null) }
        }
    }

    @Test fun fotoDoAparelho() = verificarMidia(false)

    @Test fun videoDoAparelho() = verificarMidia(true)

    private fun verificarMidia(video: Boolean) {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        inst.uiAutomation.grantRuntimePermission(ctx.packageName, Manifest.permission.READ_EXTERNAL_STORAGE)
        val resolver = ctx.contentResolver
        val pasta = "NekoTeste" + System.nanoTime()
        val nome = if (video) "local.mp4" else "local.jpg"
        val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val uri = checkNotNull(resolver.insert(base, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, nome)
            put(MediaStore.MediaColumns.MIME_TYPE, if (video) "video/mp4" else "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/$pasta/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { out ->
                if (video) inst.context.assets.open(nome).use { it.copyTo(out) }
                else check(Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.JPEG, 90, out))
            }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            aguardar(hasContentDescription("Local")).performClick()
            aguardar(hasText(tr("Todas as mídias"))).performClick()
            tela.onNodeWithText(tr("Todas as mídias")).assertIsSelected()
            aguardar(hasContentDescription(nome)).assertIsDisplayed()
            tela.onNodeWithText(pasta).assertDoesNotExist()
            tela.onNodeWithText(tr("Pastas")).performClick()
            tela.onNodeWithText(tr("Pastas")).assertIsSelected()
            aguardar(hasText(pasta)).performClick()
            aguardar(hasContentDescription(nome)).assertIsDisplayed()
            tela.onNodeWithContentDescription(tr("Voltar")).performClick()
            aguardar(hasText(tr("Todas as mídias"))).assertIsDisplayed()
            aguardar(hasText(pasta)).performClick()
            aguardar(hasContentDescription(nome)).performClick()
            // No vídeo, a barra aparece depois que o ExoPlayer está pronto.
            aguardar(hasContentDescription(tr("Enviar ao Drive"))).performClick()
            aguardar(hasText(tr("Entre em uma conta para escolher a pasta de destino."))).assertIsDisplayed()
            tela.onNodeWithText(tr("Enviar aqui")).assertDoesNotExist()
        } finally {
            resolver.delete(uri, null, null)
        }
    }
}
