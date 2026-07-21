package br.com.mateina.analytics

/**
 * Limiares de exibição — constantes de produto (seção 8.5).
 * Com dados abaixo do limiar, a UI exibe:
 * "Ainda não há registros suficientes para identificar um padrão confiável."
 */
object LimiaresProduto {
    /** Nenhuma análise é exibida com menos de 7 dias de dados. */
    const val MINIMO_DE_DIAS_PARA_ANALISE = 7

    /** Padrões por dia da semana só com pelo menos 4 semanas de histórico. */
    const val MINIMO_DE_SEMANAS_PARA_PADRAO_SEMANAL = 4

    fun baseSuficiente(diasComRegistro: Int): Boolean =
        diasComRegistro >= MINIMO_DE_DIAS_PARA_ANALISE
}
