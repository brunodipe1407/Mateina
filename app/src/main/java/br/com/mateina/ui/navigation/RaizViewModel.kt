package br.com.mateina.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mateina.data.PreferenciasDoApp
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class RaizViewModel @Inject constructor(
    preferencias: PreferenciasDoApp,
) : ViewModel() {

    /** Null enquanto o DataStore não respondeu; evita navegar antes da hora. */
    val checklistConcluido: StateFlow<Boolean?> = preferencias.checklistConcluido
        .map { concluido -> concluido as Boolean? }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
