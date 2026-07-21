package br.com.mateina.ui.execucao

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mateina.data.EventLogger
import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.db.dao.StepTemplateDao
import br.com.mateina.data.model.OrigemInicio
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina
import br.com.mateina.data.paraDominio
import br.com.mateina.routine.FaseDaExecucao
import br.com.mateina.routine.MaquinaDeExecucao
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado do cronômetro do passo TIMER (T5). */
data class EstadoTimer(
    val rodando: Boolean,
    val restanteSeg: Int,
    val metaSeg: Int,
    /** Meta atingida: hora de escolher entre encerrar ou continuar mais um bloco. */
    val aguardandoEscolha: Boolean,
)

data class ItemChecklist(val nome: String, val marcado: Boolean)

/** Estados da tela de execução — uma decisão por tela. */
sealed interface TelaExecucao {
    data object Carregando : TelaExecucao
    data object SemRotina : TelaExecucao

    data class Passo(
        val titulo: String,
        val duracaoTexto: String,
        val indice: Int,
        val total: Int,
        val tituloProximo: String?,
        val tipoPasso: TipoPasso,
        val textoVersaoMinima: String?,
        val timer: EstadoTimer?,
        val itensChecklist: List<ItemChecklist>,
    ) : TelaExecucao

    data class Celebracao(val tipoRotina: TipoRotina, val horaConclusao: String) : TelaExecucao

    /** Execução abandonada: a tela deve simplesmente fechar, sem mensagem. */
    data object Encerrada : TelaExecucao
}

@HiltViewModel
class ExecucaoViewModel @Inject constructor(
    estadoSalvo: SavedStateHandle,
    private val rotinasDao: RoutineTemplateDao,
    private val passosDao: StepTemplateDao,
    private val eventLogger: EventLogger,
    private val relogio: Clock,
) : ViewModel() {

    private val tipoRotina: TipoRotina =
        TipoRotina.valueOf(estadoSalvo.get<String>("tipo") ?: TipoRotina.MANHA.name)

    private val origem: OrigemInicio = runCatching {
        OrigemInicio.valueOf(estadoSalvo.get<String>("origem").orEmpty())
    }.getOrDefault(OrigemInicio.MANUAL)

    private val _estado = MutableStateFlow<TelaExecucao>(TelaExecucao.Carregando)
    val estado: StateFlow<TelaExecucao> = _estado.asStateFlow()

    private var maquina: MaquinaDeExecucao? = null
    private var rotinaTemplateId: Long = 0L
    private var trabalhoDoTimer: Job? = null
    private var timer: EstadoTimer? = null
    private var itensChecklist: List<ItemChecklist> = emptyList()

    /** Fila sequencial de escrita: preserva a ordem dos eventos no log. */
    private val filaDeEventos = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        viewModelScope.launch { for (gravacao in filaDeEventos) gravacao() }
        viewModelScope.launch { carregarEIniciar() }
    }

    private suspend fun carregarEIniciar() {
        val rotina = rotinasDao.ativasPorTipo(tipoRotina).firstOrNull()
        if (rotina == null) {
            _estado.value = TelaExecucao.SemRotina
            return
        }
        rotinaTemplateId = rotina.id
        val passos = passosDao.daRotina(rotina.id).map { it.paraDominio() }
        val novaMaquina = MaquinaDeExecucao(
            tipoRotina = tipoRotina,
            passos = passos,
            origem = origem,
            aoRegistrar = ::enfileirarEvento,
        )
        maquina = novaMaquina
        novaMaquina.iniciar()
        publicarFase()
    }

    private fun enfileirarEvento(tipo: TipoEvento, stepTemplateId: Long?, payload: Map<String, String>) {
        val instancia = maquina?.instanciaId
        filaDeEventos.trySend {
            eventLogger.registrar(
                tipo = tipo,
                routineInstanceId = instancia,
                routineTemplateId = rotinaTemplateId,
                stepTemplateId = stepTemplateId,
                payload = payload,
            )
        }
    }

    // ------------------------------------------------------------ ações da UI

    fun aoConcluir() = transicao { it.concluir() }

    fun aoConcluirVersaoMinima() = transicao { it.concluirVersaoMinima() }

    fun aoAdiar() = transicao { it.adiar() }

    fun aoPular() = transicao { it.pular() }

    fun aoSair() {
        pararContagem()
        maquina?.abandonar()
        _estado.value = TelaExecucao.Encerrada
    }

    fun aoIniciarTimer() {
        val m = maquina ?: return
        val meta = m.passoAtual()?.metaMinimaSeg ?: return
        m.iniciarTimer()
        iniciarContagem(meta)
    }

    /** Meta atingida e a pessoa escolheu encerrar: o desfecho é conclusão plena. */
    fun aoEncerrarTimer() = transicao { it.concluir() }

    /** Continuar por mais um bloco do mesmo tamanho; a meta permanece a mínima (ADR-08). */
    fun aoEstenderTimer() {
        val m = maquina ?: return
        val meta = m.passoAtual()?.metaMinimaSeg ?: return
        m.estenderTimer()
        iniciarContagem(meta)
    }

    /** Parar antes da meta: fez algo, e algo conta — registra como versão mínima. */
    fun aoPararTimerCedo() = transicao { it.concluirVersaoMinima() }

    fun aoAlternarItem(indice: Int) {
        itensChecklist = itensChecklist.mapIndexed { i, item ->
            if (i == indice) item.copy(marcado = !item.marcado) else item
        }
        publicarFase()
    }

    // ------------------------------------------------------------- internos

    private fun transicao(acao: (MaquinaDeExecucao) -> Unit) {
        val m = maquina ?: return
        pararContagem()
        acao(m)
        publicarFase()
    }

    private fun iniciarContagem(metaSeg: Int) {
        pararContagem()
        timer = EstadoTimer(rodando = true, restanteSeg = metaSeg, metaSeg = metaSeg, aguardandoEscolha = false)
        publicarFase()
        trabalhoDoTimer = viewModelScope.launch {
            var restante = metaSeg
            while (restante > 0) {
                delay(1_000)
                restante--
                timer = timer?.copy(restanteSeg = restante)
                publicarFase()
            }
            timer = timer?.copy(rodando = false, aguardandoEscolha = true)
            publicarFase()
        }
    }

    private fun pararContagem() {
        trabalhoDoTimer?.cancel()
        trabalhoDoTimer = null
        timer = null
    }

    private fun publicarFase() {
        val m = maquina ?: return
        when (val fase = m.fase) {
            is FaseDaExecucao.EmPasso -> {
                val passo = fase.passo
                if (passo.tipoPasso == TipoPasso.TIMER && timer == null) {
                    val meta = passo.metaMinimaSeg ?: passo.duracaoEstimadaSeg
                    timer = EstadoTimer(rodando = false, restanteSeg = meta, metaSeg = meta, aguardandoEscolha = false)
                }
                itensChecklist = when {
                    passo.tipoPasso != TipoPasso.CHECKLIST_SAIDA -> emptyList()
                    itensChecklist.isEmpty() -> ITENS_SAIDA_PADRAO.map { ItemChecklist(nome = it, marcado = false) }
                    else -> itensChecklist
                }
                _estado.value = TelaExecucao.Passo(
                    titulo = passo.titulo,
                    duracaoTexto = formatarDuracao(passo.duracaoEstimadaSeg),
                    indice = fase.indice + 1,
                    total = fase.total,
                    tituloProximo = fase.proximo?.titulo,
                    tipoPasso = passo.tipoPasso,
                    textoVersaoMinima = passo.textoVersaoMinima,
                    timer = if (passo.tipoPasso == TipoPasso.TIMER) timer else null,
                    itensChecklist = if (passo.tipoPasso == TipoPasso.CHECKLIST_SAIDA) itensChecklist else emptyList(),
                )
            }

            is FaseDaExecucao.Concluida -> {
                val hora = LocalTime.now(relogio).format(FORMATO_DE_HORA)
                _estado.value = TelaExecucao.Celebracao(tipoRotina = tipoRotina, horaConclusao = hora)
            }

            is FaseDaExecucao.Abandonada -> _estado.value = TelaExecucao.Encerrada
            is FaseDaExecucao.NaoIniciada -> _estado.value = TelaExecucao.Carregando
        }
    }

    private fun formatarDuracao(segundos: Int): String {
        val minutos = maxOf(1, Math.round(segundos / 60.0).toInt())
        return if (minutos == 1) "~1 minuto" else "~$minutos minutos"
    }

    override fun onCleared() {
        filaDeEventos.close()
        super.onCleared()
    }

    private companion object {
        val FORMATO_DE_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /** Itens padrão do checklist de saída (T6); configuráveis no Sprint 4 (T14). */
        val ITENS_SAIDA_PADRAO = listOf("Chaves", "Carteira", "Crachá")
    }
}
