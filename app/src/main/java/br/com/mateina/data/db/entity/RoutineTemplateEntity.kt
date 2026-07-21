package br.com.mateina.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import br.com.mateina.data.model.TipoRotina

/** Modelo de rotina (seção 8.2). [horarios] é JSON: alarme/lembrete por dia da semana e janela de início. */
@Entity(tableName = "routine_template")
data class RoutineTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: TipoRotina,
    val nome: String,
    val horarios: String,
    val ativo: Boolean = true,
)
