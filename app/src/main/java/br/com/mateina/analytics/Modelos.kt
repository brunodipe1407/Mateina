package br.com.mateina.analytics

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * Fração exibível de um indicador. Mantém numerador e denominador separados
 * porque todo insight exibe a própria base (seção 8.5: "Baseado em N manhãs").
 * Denominador zero não é erro: [valor] fica nulo e a UI mostra a mensagem de
 * dados insuficientes.
 */
data class Taxa(val numerador: Int, val denominador: Int) {
    init {
        require(numerador >= 0 && denominador >= 0) { "Taxa não aceita valores negativos." }
    }

    val valor: Double?
        get() = if (denominador == 0) null else numerador.toDouble() / denominador
}

/** Intervalo fechado de datas (início e fim inclusivos). */
data class Periodo(val inicio: LocalDate, val fim: LocalDate) {
    init {
        require(!fim.isBefore(inicio)) { "Fim do período não pode ser anterior ao início." }
    }

    val totalDeDias: Int = ChronoUnit.DAYS.between(inicio, fim).toInt() + 1

    fun contem(data: LocalDate): Boolean = !data.isBefore(inicio) && !data.isAfter(fim)

    fun datas(): List<LocalDate> = (0 until totalDeDias).map { inicio.plusDays(it.toLong()) }

    companion object {
        /** Período padrão dos painéis: os últimos [quantidade] dias terminando em [fim]. */
        fun ultimosDias(quantidade: Int, fim: LocalDate): Periodo =
            Periodo(fim.minusDays(quantidade - 1L), fim)
    }
}

/** Janela de início da manhã configurada pelo usuário (ex.: 06h45–07h30). */
data class JanelaInicio(val abertura: LocalTime, val fechamento: LocalTime) {
    init {
        require(!fechamento.isBefore(abertura)) { "Fechamento da janela antes da abertura." }
    }

    fun contem(hora: LocalTime): Boolean = !hora.isBefore(abertura) && !hora.isAfter(fechamento)
}

/**
 * Indicador 9 — Facilitador. Compara a taxa de ativação entre dias com e sem
 * preparação noturna NA VÉSPERA. Sempre exibir o n dos dois grupos e redigir
 * como "associação observada", jamais causalidade (ADR-11).
 */
data class ComparacaoFacilitador(
    val comPreparacao: Taxa,
    val semPreparacao: Taxa,
)
