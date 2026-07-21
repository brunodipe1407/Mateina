package br.com.mateina.data

import br.com.mateina.analytics.EventoRegistro
import br.com.mateina.data.db.entity.EventLogEntity

/** Converte a linha do event_log no modelo de domínio consumido pelo pacote analytics. */
fun EventLogEntity.paraDominio(): EventoRegistro =
    EventoRegistro(
        timestamp = timestamp,
        tipo = tipoEvento,
        routineInstanceId = routineInstanceId,
        routineTemplateId = routineTemplateId,
        stepTemplateId = stepTemplateId,
        payload = PayloadJson.decodificar(payload),
    )
