package br.com.mateina.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.mateina.data.model.TipoEvento
import java.time.Instant

/**
 * O coração do sistema (seção 8.2): log imutável e append-only.
 * Nunca há UPDATE ou DELETE de linha individual — só INSERT (ADR-05).
 * Estados e indicadores são sempre derivados por consulta.
 */
@Entity(
    tableName = "event_log",
    indices = [Index("timestamp", "tipoEvento")],
)
data class EventLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Fonte única de verdade temporal. */
    val timestamp: Instant,
    val tipoEvento: TipoEvento,
    /** UUID gerado a cada execução de rotina. */
    val routineInstanceId: String? = null,
    val routineTemplateId: Long? = null,
    val stepTemplateId: Long? = null,
    /** JSON com modo, origem, motivo, duração, escolha etc. */
    val payload: String? = null,
)
