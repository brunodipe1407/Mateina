package br.com.mateina.analytics

import br.com.mateina.data.model.TipoEvento
import java.time.Instant

/**
 * Espelho de domínio de uma linha do event_log, com o payload já decodificado.
 * É a única entrada do dicionário de indicadores — o pacote analytics não
 * conhece Room nem Android, o que o mantém testável com JUnit puro.
 */
data class EventoRegistro(
    val timestamp: Instant,
    val tipo: TipoEvento,
    val routineInstanceId: String? = null,
    val routineTemplateId: Long? = null,
    val stepTemplateId: Long? = null,
    val payload: Map<String, String> = emptyMap(),
)
