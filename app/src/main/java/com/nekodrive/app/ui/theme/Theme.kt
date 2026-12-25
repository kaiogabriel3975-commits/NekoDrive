package com.nekodrive.app.ui.theme

import android.app.Activity
import android.os.Build
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Material You (cores do papel de parede). [tema]: 0 segue o sistema, 1 claro, 2 escuro.
 * No Android 11, usa a paleta padrão do Material sem consultar cores do papel de parede.
 */
@Composable
fun NekoDriveTheme(tema: Int = 0, cor: Int = 0, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val escuro = when (tema) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val scheme = paletas.firstOrNull { it.id == cor }?.esquema(escuro)
        ?: if (Build.VERSION.SDK_INT >= 31) {
            if (escuro) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (escuro) darkColorScheme() else lightColorScheme()
        }
    val view = LocalView.current
    SideEffect {
        val janela = (view.context as? Activity)?.window ?: return@SideEffect
        // O fundo da janela acompanha o tema: nada aparece preto atrás das barras do sistema
        janela.setBackgroundDrawable(ColorDrawable(scheme.background.toArgb()))
        // ícones das barras do sistema escuros no tema claro e claros no escuro, mesmo com o tema forçado
        val c = WindowCompat.getInsetsController(janela, view)
        c.isAppearanceLightStatusBars = !escuro
        c.isAppearanceLightNavigationBars = !escuro
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
