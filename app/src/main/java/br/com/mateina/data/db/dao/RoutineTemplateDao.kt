package br.com.mateina.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import br.com.mateina.data.db.entity.RoutineTemplateEntity
import br.com.mateina.data.model.TipoRotina
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineTemplateDao {
    @Insert
    suspend fun inserir(rotina: RoutineTemplateEntity): Long

    @Update
    suspend fun atualizar(rotina: RoutineTemplateEntity)

    @Query("SELECT * FROM routine_template WHERE tipo = :tipo AND ativo = 1")
    suspend fun ativasPorTipo(tipo: TipoRotina): List<RoutineTemplateEntity>

    @Query("SELECT * FROM routine_template WHERE id = :id")
    suspend fun porId(id: Long): RoutineTemplateEntity?

    @Query("SELECT COUNT(*) FROM routine_template")
    suspend fun contagem(): Long

    @Query("SELECT * FROM routine_template")
    fun observarTodas(): Flow<List<RoutineTemplateEntity>>
}
