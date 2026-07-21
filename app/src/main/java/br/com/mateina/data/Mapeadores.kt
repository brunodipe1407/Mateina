package br.com.mateina.data

import br.com.mateina.analytics.EventoRegistro
import br.com.mateina.data.db.entity.EventLogEntity
import br.com.mateina.data.db.entity.StepTemplateEntity
import br.com.mateina.routine.PassoDeRotina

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

/** Converte o modelo de micropasso do Room no domínio consumido pelo motor de execução. */
fun StepTemplateEntity.paraDominio(): PassoDeRotina =
    PassoDeRotina(
        id = id,
        ordem = ordem,
        titulo = titulo,
        tipoPasso = tipoPasso,
        duracaoEstimadaSeg = duracaoEstimadaSeg,
        metaMinimaSeg = metaMinimaSeg,
        textoVersaoMinima = textoVersaoMinima,
    )
