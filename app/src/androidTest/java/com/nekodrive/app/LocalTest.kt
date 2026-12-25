package com.nekodrive.app

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.nekodrive.app.data.tr
import org.junit.Rule
import org.junit.Test

@SdkSuppress(minSdkVersion = 30, maxSdkVersion = 30)
class LocalTest {
    @get:Rule val tela = createAndroidComposeRule<MainActivity>()

    private fun aguardar(alvo: SemanticsMatcher): SemanticsNodeInteraction {
        tela.waitUntil(15_000) { tela.onAllNodes(alvo).fetchSemanticsNodes().isNotEmpty() }
        return tela.onNode(alvo)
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
            aguardar(hasContentDescription(nome)).assertIsDisplayed()
            tela.onNodeWithText(pasta).assertDoesNotExist()
            tela.onNodeWithText(tr("Pastas")).performClick()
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
