package br.com.mateina.data

import br.com.mateina.data.db.dao.EventLogDao
import br.com.mateina.data.db.entity.EventLogEntity
import br.com.mateina.data.model.TipoEvento
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ÚNICO escritor do event_log (regra da seção 10.2).
 * ViewModels e serviços nunca inserem eventos diretamente — sempre por aqui.
 *
 * A escrita é um INSERT por interação: trivial e à prova de bugs (seção 8.1).
 * O relógio é injetado para permitir testes determinísticos.
 */
@Singleton
class EventLogger @Inject constructor(
    private val dao: EventLogDao,
    private val relogio: Clock,
) {
    suspend fun registrar(
        tipo: TipoEvento,
        routineInstanceId: String? = null,
        routineTemplateId: Long? = null,
        stepTemplateId: Long? = null,
        payload: Map<String, String> = emptyMap(),
    ) {
        dao.inserir(
            EventLogEntity(
                timestamp = relogio.instant(),
                tipoEvento = tipo,
                routineInstanceId = routineInstanceId,
                routineTemplateId = routineTemplateId,
                stepTemplateId = stepTemplateId,
                payload = PayloadJson.codificar(payload),
            ),
        )
    }
}
