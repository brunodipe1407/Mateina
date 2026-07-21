package br.com.mateina.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "preferencias_mateina")

/** Preferências locais simples (DataStore). Dados de comportamento ficam no event_log, nunca aqui. */
@Singleton
class PreferenciasDoApp @Inject constructor(
    @ApplicationContext private val contexto: Context,
) {
    val checklistConcluido: Flow<Boolean> = contexto.dataStore.data
        .map { it[CHECKLIST_CONCLUIDO] ?: false }

    suspend fun marcarChecklistConcluido() {
        contexto.dataStore.edit { it[CHECKLIST_CONCLUIDO] = true }
    }

    private companion object {
        val CHECKLIST_CONCLUIDO = booleanPreferencesKey("checklist_confianca_concluido")
    }
}
