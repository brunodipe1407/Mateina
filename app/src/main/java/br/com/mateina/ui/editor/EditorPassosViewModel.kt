package br.com.mateina.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.db.dao.StepTemplateDao
import br.com.mateina.data.db.entity.StepTemplateEntity
import br.com.mateina.data.model.TipoPasso
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Edição dos micropassos de uma rotina (T10): reordenar, editar, adicionar e
 * remover. Configuração única e rara — sem assistente complexo.
 * Horários e janela de início chegam no Sprint 2, junto com o alarme.
 */
@HiltViewModel
class EditorPassosViewModel @Inject constructor(
    estadoSalvo: SavedStateHandle,
    rotinasDao: RoutineTemplateDao,
    private val passosDao: StepTemplateDao,
) : ViewModel() {

    private val rotinaId: Long = estadoSalvo.get<Long>("rotinaId") ?: 0L

    val passos: StateFlow<List<StepTemplateEntity>> = passosDao
        .observarDaRotina(rotinaId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _nomeDaRotina = MutableStateFlow("")
    val nomeDaRotina: StateFlow<String> = _nomeDaRotina.asStateFlow()

    init {
        viewModelScope.launch {
            _nomeDaRotina.value = rotinasDao.porId(rotinaId)?.nome.orEmpty()
        }
    }

    fun mover(passo: StepTemplateEntity, paraCima: Boolean) {
        val lista = passos.value
        val posicao = lista.indexOfFirst { it.id == passo.id }
        val vizinho = if (paraCima) posicao - 1 else posicao + 1
        if (posicao < 0 || vizinho < 0 || vizinho >= lista.size) return
        val atual = lista[posicao]
        val outro = lista[vizinho]
        viewModelScope.launch {
            passosDao.atualizarTodos(
                listOf(
                    atual.copy(ordem = outro.ordem),
                    outro.copy(ordem = atual.ordem),
                ),
            )
        }
    }

    fun salvar(passo: StepTemplateEntity) {
        viewModelScope.launch { passosDao.atualizar(passo.normalizado()) }
    }

    fun adicionar(
        titulo: String,
        tipoPasso: TipoPasso,
        duracaoEstimadaSeg: Int,
        metaMinimaSeg: Int?,
        textoVersaoMinima: String?,
    ) {
        val proximaOrdem = (passos.value.maxOfOrNull { it.ordem } ?: 0) + 1
        viewModelScope.launch {
            passosDao.inserirTodos(
                listOf(
                    StepTemplateEntity(
                        routineId = rotinaId,
                        ordem = proximaOrdem,
                        titulo = titulo,
                        tipoPasso = tipoPasso,
                        duracaoEstimadaSeg = duracaoEstimadaSeg,
                        metaMinimaSeg = metaMinimaSeg,
                        textoVersaoMinima = textoVersaoMinima,
                    ).normalizado(),
                ),
            )
        }
    }

    fun remover(passo: StepTemplateEntity) {
        viewModelScope.launch { passosDao.remover(passo) }
    }

    /** Meta mínima só faz sentido em passo TIMER; texto em branco vira nulo. */
    private fun StepTemplateEntity.normalizado(): StepTemplateEntity = copy(
        metaMinimaSeg = if (tipoPasso == TipoPasso.TIMER) metaMinimaSeg else null,
        textoVersaoMinima = textoVersaoMinima?.trim()?.ifEmpty { null },
    )
}
