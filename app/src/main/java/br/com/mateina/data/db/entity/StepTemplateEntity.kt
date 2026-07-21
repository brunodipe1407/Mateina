package br.com.mateina.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.mateina.data.model.TipoPasso

/** Modelo de micropasso (seção 8.2). [titulo] sempre começa com verbo físico concreto (seção 7). */
@Entity(
    tableName = "step_template",
    foreignKeys = [
        ForeignKey(
            entity = RoutineTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("routineId")],
)
data class StepTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val ordem: Int,
    val titulo: String,
    val tipoPasso: TipoPasso,
    val duracaoEstimadaSeg: Int,
    val metaMinimaSeg: Int? = null,
    val textoVersaoMinima: String? = null,
)
