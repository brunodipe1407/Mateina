package br.com.mateina.routine

import br.com.mateina.data.model.ChavePayload
import br.com.mateina.data.model.ModoExecucao
import br.com.mateina.data.model.OrigemInicio
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes do motor de execução (seção 4): a sequência de eventos gravada é o
 * contrato com o event_log e com o dicionário de indicadores.
 */
class MaquinaDeExecucaoTest {

    private data class Registro(
        val tipo: TipoEvento,
        val stepId: Long?,
        val payload: Map<String, String>,
    )

    private val registros = mutableListOf<Registro>()

    private fun maquina(
        passos: List<PassoDeRotina>,
        modo: ModoExecucao = ModoExecucao.NORMAL,
        tipoRotina: TipoRotina = TipoRotina.MANHA,
    ): MaquinaDeExecucao = MaquinaDeExecucao(
        tipoRotina = tipoRotina,
        passos = passos,
        modo = modo,
        origem = OrigemInicio.MANUAL,
    ) { tipo, stepId, payload ->
        registros += Registro(tipo, stepId, payload)
    }

    private fun passo(
        id: Long,
        ordem: Int,
        tipoPasso: TipoPasso = TipoPasso.SIMPLES,
        meta: Int? = null,
    ): PassoDeRotina = PassoDeRotina(
        id = id,
        ordem = ordem,
        titulo = "Passo $id",
        tipoPasso = tipoPasso,
        duracaoEstimadaSeg = 60,
        metaMinimaSeg = meta,
    )

    private fun tipos(): List<TipoEvento> = registros.map { it.tipo }

    @Test
    fun `iniciar registra routine started e apresenta o primeiro passo`() {
        val m = maquina(listOf(passo(1, 1), passo(2, 2)))
        m.iniciar()

        assertEquals(listOf(TipoEvento.ROUTINE_STARTED, TipoEvento.STEP_PRESENTED), tipos())
        assertEquals(
            mapOf(
                ChavePayload.TIPO_ROTINA to "MANHA",
                ChavePayload.MODO to "NORMAL",
                ChavePayload.ORIGEM to "MANUAL",
            ),
            registros[0].payload,
        )

        val fase = m.fase as FaseDaExecucao.EmPasso
        assertEquals(1L, fase.passo.id)
        assertEquals(0, fase.indice)
        assertEquals(2, fase.total)
        assertEquals(2L, fase.proximo?.id)
    }

    @Test
    fun `a sequencia respeita o campo ordem e nao a ordem da lista`() {
        val m = maquina(listOf(passo(9, 2), passo(7, 1)))
        m.iniciar()

        assertEquals(7L, (m.fase as FaseDaExecucao.EmPasso).passo.id)
    }

    @Test
    fun `concluir todos os passos encerra com routine completed`() {
        val m = maquina(listOf(passo(1, 1), passo(2, 2)))
        m.iniciar()
        m.concluir()
        m.concluir()

        assertEquals(
            listOf(
                TipoEvento.ROUTINE_STARTED,
                TipoEvento.STEP_PRESENTED,
                TipoEvento.STEP_COMPLETED,
                TipoEvento.STEP_PRESENTED,
                TipoEvento.STEP_COMPLETED,
                TipoEvento.ROUTINE_COMPLETED,
            ),
            tipos(),
        )
        assertTrue(m.fase is FaseDaExecucao.Concluida)
    }

    @Test
    fun `cada desfecho emite o evento correspondente com modo e tipo do passo`() {
        val m = maquina(listOf(passo(1, 1), passo(2, 2), passo(3, 3)))
        m.iniciar()
        m.pular()
        m.adiar()
        m.concluirVersaoMinima()

        val desfechos = registros.filter { it.stepId != null && it.tipo != TipoEvento.STEP_PRESENTED }
        assertEquals(
            listOf(TipoEvento.STEP_SKIPPED, TipoEvento.STEP_POSTPONED, TipoEvento.STEP_MINIMAL),
            desfechos.map { it.tipo },
        )
        desfechos.forEach {
            assertEquals("NORMAL", it.payload[ChavePayload.MODO])
            assertEquals("SIMPLES", it.payload[ChavePayload.TIPO_PASSO])
        }
        assertTrue(m.fase is FaseDaExecucao.Concluida)
    }

    @Test
    fun `timer so registra iniciar e estender em passo timer`() {
        val m = maquina(
            listOf(
                passo(1, 1),
                passo(2, 2, tipoPasso = TipoPasso.TIMER, meta = 180),
            ),
        )
        m.iniciar()

        m.iniciarTimer() // passo atual é SIMPLES: não registra nada
        assertEquals(0, registros.count { it.tipo == TipoEvento.STEP_STARTED })

        m.concluir() // avança para o passo TIMER
        m.iniciarTimer()
        m.estenderTimer()
        m.concluir()

        val iniciado = registros.single { it.tipo == TipoEvento.STEP_STARTED }
        assertEquals(2L, iniciado.stepId)
        assertEquals("TIMER", iniciado.payload[ChavePayload.TIPO_PASSO])
        assertEquals(1, registros.count { it.tipo == TipoEvento.STEP_TIMER_EXTENDED })
        assertTrue(m.fase is FaseDaExecucao.Concluida)
    }

    @Test
    fun `abandonar registra routine abandoned e ignora acoes seguintes`() {
        val m = maquina(listOf(passo(1, 1), passo(2, 2)))
        m.iniciar()
        m.abandonar()

        val totalAposAbandono = registros.size
        m.concluir()
        m.pular()
        m.abandonar()

        assertEquals(TipoEvento.ROUTINE_ABANDONED, registros.last().tipo)
        assertEquals(totalAposAbandono, registros.size)
        assertTrue(m.fase is FaseDaExecucao.Abandonada)
    }

    @Test
    fun `rotina vazia conclui imediatamente`() {
        val m = maquina(emptyList())
        m.iniciar()

        assertEquals(listOf(TipoEvento.ROUTINE_STARTED, TipoEvento.ROUTINE_COMPLETED), tipos())
        assertTrue(m.fase is FaseDaExecucao.Concluida)
    }

    @Test
    fun `modo resgate propaga nos payloads dos desfechos`() {
        val m = maquina(listOf(passo(1, 1)), modo = ModoExecucao.RESGATE)
        m.iniciar()
        m.concluir()

        // É este payload que o indicador de retomadas (seção 8.5, nº 10) lê.
        assertEquals("RESGATE", registros[0].payload[ChavePayload.MODO])
        val desfecho = registros.single { it.tipo == TipoEvento.STEP_COMPLETED }
        assertEquals("RESGATE", desfecho.payload[ChavePayload.MODO])
    }
}
