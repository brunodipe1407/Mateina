package br.com.mateina.routine

import br.com.mateina.data.model.TipoPasso

/**
 * Modelo de domínio de um micropasso em execução — espelho leve do
 * step_template, sem dependência de Room, para manter o motor puro e testável.
 */
data class PassoDeRotina(
    val id: Long,
    val ordem: Int,
    val titulo: String,
    val tipoPasso: TipoPasso,
    val duracaoEstimadaSeg: Int,
    val metaMinimaSeg: Int? = null,
    val textoVersaoMinima: String? = null,
)
