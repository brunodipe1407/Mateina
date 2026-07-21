package br.com.mateina.routine

import br.com.mateina.data.model.ChavePayload
import br.com.mateina.data.model.ModoExecucao
import br.com.mateina.data.model.OrigemInicio
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina
import java.util.UUID

/** Fase atual da execução — a UI exibe exatamente UMA decisão por vez (princípio 1). */
sealed interface FaseDaExecucao {
    data object NaoIniciada : FaseDaExecucao

    data class EmPasso(
        val passo: PassoDeRotina,
        val indice: Int,
        val total: Int,
        /** Prévia discreta do próximo passo (seção 4.2); nunca a lista completa. */
        val proximo: PassoDeRotina?,
    ) : FaseDaExecucao

    data object Concluida : FaseDaExecucao
    data object Abandonada : FaseDaExecucao
}

/**
 * O motor único dos três modos (seção 4): sequência ordenada de micropassos,
 * execução um-por-tela, log de eventos automático. Os modos diferem apenas
 * no gatilho, no conteúdo (lista de passos recebida) e no tom da UI.
 *
 * Classe pura (sem Android, sem IO): cada transição chama [aoRegistrar] com o
 * evento a gravar; quem conecta isso ao EventLogger é o ViewModel. Os payloads
 * seguem as convenções lidas pelo DicionarioIndicadores.
 */
class MaquinaDeExecucao(
    val tipoRotina: TipoRotina,
    passos: List<PassoDeRotina>,
    private val modo: ModoExecucao = ModoExecucao.NORMAL,
    private val origem: OrigemInicio = OrigemInicio.MANUAL,
    private val aoRegistrar: (tipo: TipoEvento, stepTemplateId: Long?, payload: Map<String, String>) -> Unit,
) {
    /** UUID novo a cada execução (seção 8.2 — routineInstanceId). */
    val instanciaId: String = UUID.randomUUID().toString()

    private val fila: List<PassoDeRotina> = passos.sortedBy { it.ordem }

    var fase: FaseDaExecucao = FaseDaExecucao.NaoIniciada
        private set

    fun iniciar() {
        check(fase == FaseDaExecucao.NaoIniciada) { "A rotina já foi iniciada." }
        aoRegistrar(
            TipoEvento.ROUTINE_STARTED,
            null,
            mapOf(
                ChavePayload.TIPO_ROTINA to tipoRotina.name,
                ChavePayload.MODO to modo.name,
                ChavePayload.ORIGEM to origem.name,
            ),
        )
        apresentar(0)
    }

    fun concluir() = registrarDesfecho(TipoEvento.STEP_COMPLETED)

    /** Versão mínima conta como meta cumprida (seção 8.4) — o evento é distinto, o mérito é o mesmo. */
    fun concluirVersaoMinima() = registrarDesfecho(TipoEvento.STEP_MINIMAL)

    fun adiar() = registrarDesfecho(TipoEvento.STEP_POSTPONED)

    /** Pular está sempre disponível e nunca gera mensagem negativa (seção 4.2). */
    fun pular() = registrarDesfecho(TipoEvento.STEP_SKIPPED)

    /** Toque em Iniciar do passo TIMER — habilita a latência real apresentada → iniciada (ADR-06). */
    fun iniciarTimer() {
        val passo = passoAtual() ?: return
        if (passo.tipoPasso != TipoPasso.TIMER) return
        aoRegistrar(TipoEvento.STEP_STARTED, passo.id, payloadDePasso(passo))
    }

    /** Continuar por mais um bloco: registrado, mas a meta permanece a mínima (ADR-08). */
    fun estenderTimer() {
        val passo = passoAtual() ?: return
        if (passo.tipoPasso != TipoPasso.TIMER) return
        aoRegistrar(TipoEvento.STEP_TIMER_EXTENDED, passo.id, payloadDePasso(passo))
    }

    /** Sair no meio: registra sem julgamento e encerra a instância. */
    fun abandonar() {
        if (fase is FaseDaExecucao.Concluida || fase is FaseDaExecucao.Abandonada) return
        aoRegistrar(TipoEvento.ROUTINE_ABANDONED, null, payloadDeRotina())
        fase = FaseDaExecucao.Abandonada
    }

    fun passoAtual(): PassoDeRotina? = (fase as? FaseDaExecucao.EmPasso)?.passo

    private fun apresentar(indice: Int) {
        if (indice >= fila.size) {
            aoRegistrar(TipoEvento.ROUTINE_COMPLETED, null, payloadDeRotina())
            fase = FaseDaExecucao.Concluida
            return
        }
        val passo = fila[indice]
        aoRegistrar(TipoEvento.STEP_PRESENTED, passo.id, payloadDePasso(passo))
        fase = FaseDaExecucao.EmPasso(
            passo = passo,
            indice = indice,
            total = fila.size,
            proximo = fila.getOrNull(indice + 1),
        )
    }

    private fun registrarDesfecho(tipo: TipoEvento) {
        val atual = fase as? FaseDaExecucao.EmPasso ?: return
        aoRegistrar(tipo, atual.passo.id, payloadDePasso(atual.passo))
        apresentar(atual.indice + 1)
    }

    private fun payloadDePasso(passo: PassoDeRotina): Map<String, String> = mapOf(
        ChavePayload.MODO to modo.name,
        ChavePayload.TIPO_PASSO to passo.tipoPasso.name,
    )

    private fun payloadDeRotina(): Map<String, String> = mapOf(
        ChavePayload.TIPO_ROTINA to tipoRotina.name,
        ChavePayload.MODO to modo.name,
    )
}
