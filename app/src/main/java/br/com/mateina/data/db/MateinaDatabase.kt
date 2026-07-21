package br.com.mateina.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import br.com.mateina.data.db.dao.EventLogDao
import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.db.dao.StepTemplateDao
import br.com.mateina.data.db.entity.EventLogEntity
import br.com.mateina.data.db.entity.RoutineTemplateEntity
import br.com.mateina.data.db.entity.StepTemplateEntity

/**
 * Banco local (seção 8.2). daily_context chega na v2.
 * O esquema exportado fica versionado em app/schemas (base para migrações futuras).
 */
@Database(
    entities = [
        RoutineTemplateEntity::class,
        StepTemplateEntity::class,
        EventLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class MateinaDatabase : RoomDatabase() {
    abstract fun eventLogDao(): EventLogDao
    abstract fun routineTemplateDao(): RoutineTemplateDao
    abstract fun stepTemplateDao(): StepTemplateDao
}
