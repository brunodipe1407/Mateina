package br.com.mateina.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.db.entity.RoutineTemplateEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class EditorRotinasViewModel @Inject constructor(
    rotinasDao: RoutineTemplateDao,
) : ViewModel() {

    val rotinas: StateFlow<List<RoutineTemplateEntity>> = rotinasDao
        .observarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
