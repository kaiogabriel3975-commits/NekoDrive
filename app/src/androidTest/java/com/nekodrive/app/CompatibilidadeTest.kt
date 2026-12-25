package com.nekodrive.app

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.nekodrive.app.ui.LocalVidro
import com.nekodrive.app.ui.Vidro
import com.nekodrive.app.ui.fonteVidro
import com.nekodrive.app.ui.galeria.blurPrevia
import com.nekodrive.app.ui.galeria.parametrosPip
import com.nekodrive.app.ui.galeria.PipAoSair
import com.nekodrive.app.ui.vidro
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

@SdkSuppress(minSdkVersion = 30, maxSdkVersion = 30)
class CompatibilidadeTest {
    private val inst get() = InstrumentationRegistry.getInstrumentation()

    @Test fun previaSuavizaBorda() = verificarBorda(false)
    @Test fun vidroSuavizaBorda() = verificarBorda(true)

    private fun verificarBorda(vidro: Boolean) {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            app.onActivity { activity ->
                activity.setContent {
                    val ambiente = remember { Vidro(HazeState(), HazeStyle(tints = emptyList(), blurRadius = 24.dp), fundoSolido = Color.Black) }
                    CompositionLocalProvider(LocalVidro provides ambiente) {
                        Box(Modifier.fillMaxSize()) {
                            val tela = Modifier.fillMaxSize()
                            Canvas(if (vidro) tela.fonteVidro() else tela.blurPrevia()) {
                                drawRect(Color.Black)
                                drawRect(Color.White, size = Size(size.width / 2, size.height))
                            }
                            if (vidro) Box(tela.vidro())
                        }
                    }
                }
            }
            inst.waitForIdleSync()
            SystemClock.sleep(700)
            val fim = CountDownLatch(1)
            lateinit var imagem: Bitmap
            var status = -1
            app.onActivity { activity ->
                val view = activity.window.decorView
                imagem = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                PixelCopy.request(activity.window, imagem, {
                    status = it
                    fim.countDown()
                }, Handler(Looper.getMainLooper()))
            }
            assertTrue(fim.await(5, TimeUnit.SECONDS))
            assertEquals(PixelCopy.SUCCESS, status)
            val w = imagem.width
            fun valor(x: Int) = android.graphics.Color.red(imagem.getPixel(x, imagem.height / 2))
            val claro = valor(w / 4)
            val escuro = valor(w * 3 / 4)
            assertTrue("Extremos $claro e $escuro", claro - escuro > 60)
            val meio = (w / 4..w * 3 / 4).count { valor(it) in (escuro + 5)..(claro - 5) }
            assertTrue("Borda suavizada em apenas $meio pixels", meio >= 4)
        }
    }

    @Test fun inicioAtivaPipComParametrosDaApi30() {
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            app.onActivity { activity ->
                activity.setPictureInPictureParams(parametrosPip(false).build())
                activity.setContent {
                    PipAoSair(activity, true, remember { parametrosPip(true).build() })
                }
            }
            inst.waitForIdleSync()
            SystemClock.sleep(500)
            inst.uiAutomation.executeShellCommand("input keyevent KEYCODE_HOME").close()
            SystemClock.sleep(1800)
            app.onActivity { assertTrue(it.isInPictureInPictureMode) }
        }
    }
}
