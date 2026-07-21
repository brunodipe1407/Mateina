package br.com.mateina.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import br.com.mateina.data.db.entity.EventLogEntity
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Acesso ao event_log. A escrita passa exclusivamente pelo EventLogger
 * (regra da seção 10.2); nenhum ViewModel insere eventos diretamente.
 */
@Dao
interface EventLogDao {
    @Insert
    suspend fun inserir(evento: EventLogEntity): Long

    @Query("SELECT * FROM event_log WHERE timestamp BETWEEN :inicio AND :fim ORDER BY timestamp ASC")
    suspend fun entre(inicio: Instant, fim: Instant): List<EventLogEntity>

    @Query("SELECT * FROM event_log ORDER BY timestamp ASC")
    fun observarTodos(): Flow<List<EventLogEntity>>

    @Query("SELECT COUNT(*) FROM event_log")
    suspend fun contagem(): Long
}
