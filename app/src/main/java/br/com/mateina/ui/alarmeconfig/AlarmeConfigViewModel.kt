package br.com.mateina.ui.alarmeconfig

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mateina.alarm.AlarmScheduler
import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.db.entity.RoutineTemplateEntity
import br.com.mateina.data.model.ConfiguracaoDeHorarios
import br.com.mateina.data.model.HorariosJson
import br.com.mateina.data.model.TipoRotina
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Horários do despertador e janela de início (seções 5.3 e 8.2): horários
 * independentes por dia da semana, gravados no routine_template da manhã.
 * Salvar reagenda o próximo disparo na hora.
 */
@HiltViewModel
class AlarmeConfigViewModel @Inject constructor(
    private val rotinasDao: RoutineTemplateDao,
    private val scheduler: AlarmScheduler,
) : ViewModel() {

    data class Estado(
        val carregando: Boolean = true,
        val alarmes: Map<DayOfWeek, LocalTime?> = DayOfWeek.entries.associateWith { null },
        val janelaInicio: LocalTime? = null,
        val janelaFim: LocalTime? = null,
        val salvo: Boolean = false,
    )

    private var rotina: RoutineTemplateEntity? = null

    private val _estado = MutableStateFlow(Estado())
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val encontrada = rotinasDao.ativasPorTipo(TipoRotina.MANHA).firstOrNull()
            rotina = encontrada
            val config = HorariosJson.decodificar(encontrada?.horarios)
            val alarmes = config.alarmesPorDia()
            _estado.value = Estado(
                carregando = false,
                alarmes = DayOfWeek.entries.associateWith { alarmes[it] },
                janelaInicio = horaOuNulo(config.janelaInicio),
                janelaFim = horaOuNulo(config.janelaFim),
            )
        }
    }

    fun definirAlarme(dia: DayOfWeek, hora: LocalTime?) {
        _estado.update { it.copy(alarmes = it.alarmes + (dia to hora), salvo = false) }
    }

    fun definirJanelaInicio(hora: LocalTime) {
        _estado.update { it.copy(janelaInicio = hora, salvo = false) }
    }

    fun definirJanelaFim(hora: LocalTime) {
        _estado.update { it.copy(janelaFim = hora, salvo = false) }
    }

    fun salvar() {
        val atual = rotina ?: return
        val instantaneo = _estado.value
        val config = ConfiguracaoDeHorarios(
            alarmes = instantaneo.alarmes
                .mapNotNull { (dia, hora) -> hora?.let { dia.name to FORMATO.format(it) } }
                .toMap(),
            janelaInicio = instantaneo.janelaInicio?.let(FORMATO::format),
            janelaFim = instantaneo.janelaFim?.let(FORMATO::format),
        )
        viewModelScope.launch {
            val atualizada = atual.copy(horarios = HorariosJson.codificar(config))
            rotinasDao.atualizar(atualizada)
            rotina = atualizada
            scheduler.reagendarProximo()
            _estado.update { it.copy(salvo = true) }
        }
    }

    private fun horaOuNulo(texto: String?): LocalTime? =
        texto?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

    private companion object {
        val FORMATO: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
