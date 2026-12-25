package com.nekodrive.app.ui

/** Preferências locais. O perfil automático nunca grava a redução temporária como escolha do usuário. */
enum class Perfil { AUTOMATICO, ECONOMICO, EQUILIBRADO, ALTA, PERSONALIZADO }

data class QualidadeVisual(
    val escala: Int,
    val reflexosFps: Int,
    val gifs: Int,
    val decodificacoes: Int,
    val ladoFoto: Int,
) {
    /** Limita só o relógio dos reflexos. Preserva a preferência e os perfis de menor consumo. */
    fun paraAnimacoes(leves: Boolean) =
        if (leves && reflexosFps > 20) copy(reflexosFps = 20) else this

    companion object {
        val economica = QualidadeVisual(25, 15, 1, 1, 1600)
        val equilibrada = QualidadeVisual(50, 30, 3, 2, 2400)
        val alta = QualidadeVisual(100, 60, 6, 4, 3200)
        val niveis = listOf(economica, equilibrada, alta)
    }
}

data class PreferenciaVisual(
    val perfil: Perfil = Perfil.AUTOMATICO,
    val escala: Int = 50,
    val fps: Int = 30,
    val gifs: Int = 3,
    val decodificacoes: Int = 2,
) {
    fun resolver(nivel: Int, penalidade: Int, economizar: Boolean): QualidadeVisual {
        val base = QualidadeVisual.niveis[nivel.coerceIn(0, 2)]
        return when (perfil) {
            Perfil.AUTOMATICO -> if (economizar) QualidadeVisual.economica
                else QualidadeVisual.niveis[(nivel - penalidade).coerceIn(0, 2)]
            Perfil.ECONOMICO -> QualidadeVisual.economica
            Perfil.EQUILIBRADO -> QualidadeVisual.equilibrada
            Perfil.ALTA -> QualidadeVisual.alta
            Perfil.PERSONALIZADO -> base.copy(
                escala = escala.coerceIn(25, 100), reflexosFps = fps.coerceIn(10, 60),
                gifs = gifs.coerceIn(0, 6), decodificacoes = decodificacoes.coerceIn(1, 4),
            )
        }
    }
}

/** Janela de 60 quadros desenhados. Cai após 2 janelas ruins, recupera um nível após 5 boas. */
internal class AvaliadorQuadros(private val maximo: Int) {
    private var total = 0
    private var atrasados = 0
    private var boas = 0
    private var ruins = 0
    var penalidade = 0
        private set

    fun registrar(duracao: Long, prazo: Long): Boolean {
        if (prazo <= 0L || duracao <= 0L) return false
        if (duracao > prazo) atrasados++
        if (++total < 60) return false
        ruins = if (atrasados >= 12) ruins + 1 else 0
        boas = if (atrasados <= 3) boas + 1 else 0
        total = 0
        atrasados = 0
        val antes = penalidade
        if (ruins >= 2) {
            penalidade = minOf(maximo, penalidade + 1)
            ruins = 0
        } else if (boas >= 5) {
            penalidade = maxOf(0, penalidade - 1)
            boas = 0
        }
        return antes != penalidade
    }
}

/** GIF sem tamanho conhecido ou acima de 2 MiB só abre por solicitação do usuário. */
internal fun permiteGifOriginal(bytes: Long?) = bytes != null && bytes in 1L..(2L * 1024 * 1024)
