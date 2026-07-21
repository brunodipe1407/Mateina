package br.com.mateina.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import br.com.mateina.data.db.entity.StepTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StepTemplateDao {
    @Insert
    suspend fun inserirTodos(passos: List<StepTemplateEntity>): List<Long>

    @Update
    suspend fun atualizar(passo: StepTemplateEntity)

    @Update
    suspend fun atualizarTodos(passos: List<StepTemplateEntity>)

    @Delete
    suspend fun remover(passo: StepTemplateEntity)

    @Query("SELECT * FROM step_template WHERE routineId = :routineId ORDER BY ordem ASC")
    suspend fun daRotina(routineId: Long): List<StepTemplateEntity>

    @Query("SELECT * FROM step_template WHERE routineId = :routineId ORDER BY ordem ASC")
    fun observarDaRotina(routineId: Long): Flow<List<StepTemplateEntity>>
}
