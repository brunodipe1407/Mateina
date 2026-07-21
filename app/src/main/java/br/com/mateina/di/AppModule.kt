package br.com.mateina.di

import android.content.Context
import androidx.room.Room
import br.com.mateina.data.db.MateinaDatabase
import br.com.mateina.data.db.dao.EventLogDao
import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.db.dao.StepTemplateDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun bancoDeDados(@ApplicationContext contexto: Context): MateinaDatabase =
        Room.databaseBuilder(contexto, MateinaDatabase::class.java, "mateina.db").build()

    @Provides
    fun eventLogDao(db: MateinaDatabase): EventLogDao = db.eventLogDao()

    @Provides
    fun routineTemplateDao(db: MateinaDatabase): RoutineTemplateDao = db.routineTemplateDao()

    @Provides
    fun stepTemplateDao(db: MateinaDatabase): StepTemplateDao = db.stepTemplateDao()

    @Provides
    @Singleton
    fun relogio(): Clock = Clock.systemDefaultZone()

    /**
     * Escopo que sobrevive a Activities: usado para gravar eventos disparados
     * por telas que fecham em seguida (ex.: AlarmActivity) sem perder o INSERT.
     */
    @Provides
    @Singleton
    fun escopoDoApp(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
