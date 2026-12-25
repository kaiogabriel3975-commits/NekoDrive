package com.nekodrive.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal data class Paleta(val id: Int, val nome: String, val claro: Color, val escuro: Color)

internal val paletas = listOf(
    Paleta(1, "Azul", Color(0xFF2159A5), Color(0xFFA8CBFF)),
    Paleta(2, "Violeta", Color(0xFF6D42AB), Color(0xFFD4B8FF)),
    Paleta(3, "Rosa", Color(0xFFA22E69), Color(0xFFFFB1D5)),
    Paleta(4, "Coral", Color(0xFFA63C33), Color(0xFFFFB4A8)),
    Paleta(5, "Âmbar", Color(0xFF865300), Color(0xFFFFC466)),
    Paleta(6, "Verde", Color(0xFF236C40), Color(0xFF8BDEAA)),
    Paleta(7, "Turquesa", Color(0xFF006B68), Color(0xFF77DBD4)),
)

internal fun Paleta.esquema(noite: Boolean): androidx.compose.material3.ColorScheme {
    val base = if (noite) darkColorScheme() else lightColorScheme()
    val destaque = if (noite) escuro else claro
    val sobre = if (noite) Color(0xFF111318) else Color.White
    val tinta = if (noite) Color(0xFFF1F2F5) else Color(0xFF191B20)
    val neutro = if (noite) Color(0xFF101114) else Color(0xFFFEFDFF)
    fun tom(fracao: Float) = lerp(neutro, destaque, fracao)
    val fundo = tom(0.035f)
    val caixa = tom(if (noite) 0.24f else 0.17f)
    val secundario = lerp(destaque, tinta, 0.35f)
    return base.copy(
        primary = destaque, onPrimary = sobre, primaryContainer = caixa, onPrimaryContainer = tinta,
        secondary = secundario, onSecondary = sobre, secondaryContainer = tom(0.15f), onSecondaryContainer = tinta,
        tertiary = destaque, onTertiary = sobre, tertiaryContainer = caixa, onTertiaryContainer = tinta,
        inversePrimary = if (noite) claro else escuro,
        background = fundo, onBackground = tinta, surface = fundo, onSurface = tinta,
        surfaceTint = destaque, surfaceVariant = tom(0.12f), onSurfaceVariant = lerp(tinta, destaque, 0.32f),
        surfaceContainerLowest = neutro, surfaceContainerLow = tom(0.055f),
        surfaceContainer = tom(0.08f), surfaceContainerHigh = tom(0.105f),
        surfaceContainerHighest = tom(0.14f), surfaceBright = tom(if (noite) 0.18f else 0.02f),
        surfaceDim = tom(if (noite) 0.02f else 0.18f),
        outline = lerp(tinta, neutro, 0.4f), outlineVariant = tom(0.27f),
    )
}
