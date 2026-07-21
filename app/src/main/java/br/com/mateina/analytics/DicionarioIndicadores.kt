package br.com.mateina.analytics

import br.com.mateina.data.model.ChavePayload
import br.com.mateina.data.model.ModoExecucao
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

/**
 * Dicionário de indicadores (seção 8.5) — o papel de trabalho do app.
 *
 * Todas as funções são puras: recebem a lista de eventos (derivada do event_log)
 * e devolvem valores; nada aqui grava estado. Cada fórmula tem caso de teste
 * unitário correspondente (critério de aceite do Sprint 0).
 *
 * Convenções herdadas da especificação:
 * - Estados de passo são DERIVADOS de eventos (seção 8.4); versão mínima,
 *   substituição e retomada contam como desfecho positivo.
 * - Latência usa MEDIANA, nunca média (ADR-11).
 * - O funil usa denominador fixo: dias com rotina iniciada (ADR-12).
 * - Um evento pertence ao dia de seu timestamp na [zona] configurada.
 */
class DicionarioIndicadores(private val zona: ZoneId) {

    // ------------------------------------------------------------------ 1 e 2

    /** Indicador 1 — Taxa de ativação: dias com ROUTINE_STARTED(MANHA) ÷ dias do período. */
    fun taxaDeAtivacao(eventos: List<EventoRegistro>, periodo: Periodo): Taxa =
        Taxa(diasComInicioDeRotina(eventos, periodo, TipoRotina.MANHA).size, periodo.totalDeDias)

    /** Indicador 2 — Preparação noturna: dias com ROUTINE_STARTED(NOITE) ÷ dias do período. */
    fun preparacaoNoturna(eventos: List<EventoRegistro>, periodo: Periodo): Taxa =
        Taxa(diasComInicioDeRotina(eventos, periodo, TipoRotina.NOITE).size, periodo.totalDeDias)

    // -------------------------------------------------------------------- 3

    /**
     * Indicador 3 — Início na janela: dias com o PRIMEIRO início da manhã dentro
     * da janela configurada ÷ dias com início. Dias sem início não entram no denominador.
     */
    fun inicioNaJanela(eventos: List<EventoRegistro>, periodo: Periodo, janela: JanelaInicio): Taxa {
        val primeiroInicioPorDia = eventos.asSequence()
            .filter { ehInicioDeRotina(it, TipoRotina.MANHA) && periodo.contem(dataDe(it)) }
            .groupBy { dataDe(it) }
            .mapValues { (_, doDia) -> doDia.minBy { it.timestamp } }
        val dentroDaJanela = primeiroInicioPorDia.values.count {
            janela.contem(it.timestamp.atZone(zona).toLocalTime())
        }
        return Taxa(dentroDaJanela, primeiroInicioPorDia.size)
    }

    // -------------------------------------------------------------------- 4

    /**
     * Indicador 4 — Latência de início: MEDIANA (nunca média; ADR-11) do intervalo
     * entre a apresentação do 1º passo e a primeira reação a ele, por instância de
     * rotina da manhã iniciada no período. Rótulo de exibição: "tempo típico".
     *
     * Modelo híbrido de toques (ADR-06): em passos TIMER a reação é STEP_STARTED
     * (latência real); em passos SIMPLES é o próprio desfecho (aproximação honesta,
     * declarada como tal nos painéis).
     */
    fun latenciaDeInicio(eventos: List<EventoRegistro>, periodo: Periodo): Duration? {
        val instanciasDaManha = eventos.asSequence()
            .filter { ehInicioDeRotina(it, TipoRotina.MANHA) && periodo.contem(dataDe(it)) }
            .mapNotNull { it.routineInstanceId }
            .toSet()

        val latencias = instanciasDaManha.mapNotNull { instancia ->
            val daInstancia = eventos.filter { it.routineInstanceId == instancia }
            val apresentacao = daInstancia
                .filter { it.tipo == TipoEvento.STEP_PRESENTED }
                .minByOrNull { it.timestamp }
                ?: return@mapNotNull null
            val reacao = daInstancia
                .filter {
                    it.stepTemplateId == apresentacao.stepTemplateId &&
                        it.tipo in EVENTOS_DE_REACAO &&
                        !it.timestamp.isBefore(apresentacao.timestamp)
                }
                .minByOrNull { it.timestamp }
                ?: return@mapNotNull null
            Duration.between(apresentacao.timestamp, reacao.timestamp)
        }
        return mediana(latencias)
    }

    // -------------------------------------------------------------------- 5

    /**
     * Indicador 5 — Taxa de retomada: dias com RESCUE_ACCEPTED e ≥1 desfecho
     * positivo em modo RESGATE ÷ dias com RESCUE_OFFERED.
     */
    fun taxaDeRetomada(eventos: List<EventoRegistro>, periodo: Periodo): Taxa {
        val diasComOferta = diasDe(eventos, periodo) { it.tipo == TipoEvento.RESCUE_OFFERED }
        val diasComAceite = diasDe(eventos, periodo) { it.tipo == TipoEvento.RESCUE_ACCEPTED }
        val diasComResgatePositivo = diasComDesfechoPositivo(eventos, periodo, ModoExecucao.RESGATE)
        return Taxa((diasComAceite intersect diasComResgatePositivo).size, diasComOferta.size)
    }

    // -------------------------------------------------------------------- 6

    /**
     * Indicador 6 — Meta mínima de movimento: dias com STEP_COMPLETED ou STEP_MINIMAL
     * do passo TIMER ÷ dias do período. Versão mínima é SUCESSO PLENO (ADR-08);
     * a redação nunca usa "apenas".
     */
    fun metaMinimaDeMovimento(eventos: List<EventoRegistro>, periodo: Periodo): Taxa {
        val diasComMovimento = diasDe(eventos, periodo) {
            (it.tipo == TipoEvento.STEP_COMPLETED || it.tipo == TipoEvento.STEP_MINIMAL) &&
                it.payload[ChavePayload.TIPO_PASSO] == TipoPasso.TIMER.name
        }
        return Taxa(diasComMovimento.size, periodo.totalDeDias)
    }

    // -------------------------------------------------------------------- 7

    /**
     * Indicador 7 — Funil da rotina da manhã, por etapa: dias com desfecho positivo
     * na etapa ÷ dias em que a rotina foi INICIADA (denominador fixo, ADR-12 —
     * evita distorção por adiamentos a montante).
     */
    fun funilDaRotina(eventos: List<EventoRegistro>, periodo: Periodo): Map<Long, Taxa> {
        val diasIniciados = diasComInicioDeRotina(eventos, periodo, TipoRotina.MANHA)
        if (diasIniciados.isEmpty()) return emptyMap()

        val instanciasDaManha = instanciasDe(eventos, TipoRotina.MANHA)
        return eventos.asSequence()
            .filter {
                it.routineInstanceId in instanciasDaManha &&
                    it.stepTemplateId != null &&
                    periodo.contem(dataDe(it))
            }
            .groupBy { it.stepTemplateId!! }
            .mapValues { (_, daEtapa) ->
                val diasPositivos = daEtapa
                    .filter { it.tipo in DESFECHOS_POSITIVOS }
                    .map { dataDe(it) }
                    .toSet()
                Taxa(diasPositivos.size, diasIniciados.size)
            }
    }

    // -------------------------------------------------------------------- 8

    /**
     * Indicador 8 — Ponto de atrito: etapa com a maior soma de STEP_POSTPONED +
     * STEP_SKIPPED + não-iniciada no período. "Não-iniciada" é derivada (seção 8.4):
     * STEP_PRESENTED sem nenhum evento de desfecho na mesma instância.
     * Empate é resolvido pelo menor stepTemplateId, para resultado determinístico.
     */
    fun pontoDeAtrito(eventos: List<EventoRegistro>, periodo: Periodo): Long? {
        val eventosDePasso = eventos.filter {
            it.stepTemplateId != null && it.routineInstanceId != null && periodo.contem(dataDe(it))
        }
        val atritoPorEtapa = mutableMapOf<Long, Int>()
        eventosDePasso
            .groupBy { it.routineInstanceId!! to it.stepTemplateId!! }
            .forEach { (chave, doPasso) ->
                var atrito = doPasso.count {
                    it.tipo == TipoEvento.STEP_POSTPONED || it.tipo == TipoEvento.STEP_SKIPPED
                }
                val naoIniciada = doPasso.any { it.tipo == TipoEvento.STEP_PRESENTED } &&
                    doPasso.none { it.tipo in DESFECHOS_DE_PASSO }
                if (naoIniciada) atrito += 1
                if (atrito > 0) atritoPorEtapa.merge(chave.second, atrito, Int::plus)
            }
        return atritoPorEtapa.entries
            .maxWithOrNull(compareBy({ it.value }, { -it.key }))
            ?.key
    }

    // -------------------------------------------------------------------- 9

    /**
     * Indicador 9 — Facilitador: taxa de ativação nos dias COM preparação noturna
     * na véspera versus nos dias SEM. A véspera pode estar fora do período.
     * Exibir sempre o n dos dois grupos; redigir como associação, nunca causa (ADR-11).
     */
    fun facilitadorPreparacaoNoturna(
        eventos: List<EventoRegistro>,
        periodo: Periodo,
    ): ComparacaoFacilitador {
        val diasBeneficiadosPelaVespera = eventos.asSequence()
            .filter { ehInicioDeRotina(it, TipoRotina.NOITE) }
            .map { dataDe(it).plusDays(1) }
            .toSet()
        val diasAtivados = diasComInicioDeRotina(eventos, periodo, TipoRotina.MANHA)
        val (comPreparacao, semPreparacao) = periodo.datas()
            .partition { it in diasBeneficiadosPelaVespera }
        return ComparacaoFacilitador(
            comPreparacao = Taxa(comPreparacao.count { it in diasAtivados }, comPreparacao.size),
            semPreparacao = Taxa(semPreparacao.count { it in diasAtivados }, semPreparacao.size),
        )
    }

    // ------------------------------------------------------------------- 10

    /**
     * Indicador 10 — Retomadas no período: contagem de DIAS com desfecho positivo
     * em modo RESGATE. Métrica de destaque emocional (ADR-07): mede a volta,
     * não a perfeição.
     */
    fun retomadasNoPeriodo(eventos: List<EventoRegistro>, periodo: Periodo): Int =
        diasComDesfechoPositivo(eventos, periodo, ModoExecucao.RESGATE).size

    // ------------------------------------------------------------- utilitários

    private fun dataDe(evento: EventoRegistro): LocalDate =
        evento.timestamp.atZone(zona).toLocalDate()

    private fun ehInicioDeRotina(evento: EventoRegistro, tipo: TipoRotina): Boolean =
        evento.tipo == TipoEvento.ROUTINE_STARTED &&
            evento.payload[ChavePayload.TIPO_ROTINA] == tipo.name

    private fun diasComInicioDeRotina(
        eventos: List<EventoRegistro>,
        periodo: Periodo,
        tipo: TipoRotina,
    ): Set<LocalDate> = diasDe(eventos, periodo) { ehInicioDeRotina(it, tipo) }

    private fun instanciasDe(eventos: List<EventoRegistro>, tipo: TipoRotina): Set<String> =
        eventos.asSequence()
            .filter { ehInicioDeRotina(it, tipo) }
            .mapNotNull { it.routineInstanceId }
            .toSet()

    private fun diasComDesfechoPositivo(
        eventos: List<EventoRegistro>,
        periodo: Periodo,
        somenteModo: ModoExecucao? = null,
    ): Set<LocalDate> = diasDe(eventos, periodo) {
        it.tipo in DESFECHOS_POSITIVOS &&
            (somenteModo == null || it.payload[ChavePayload.MODO] == somenteModo.name)
    }

    private inline fun diasDe(
        eventos: List<EventoRegistro>,
        periodo: Periodo,
        crossinline filtro: (EventoRegistro) -> Boolean,
    ): Set<LocalDate> = eventos.asSequence()
        .filter { filtro(it) && periodo.contem(dataDe(it)) }
        .map { dataDe(it) }
        .toSet()

    companion object {
        /** Desfechos que contam como sucesso (seção 8.4): concluída, mínima e substituída. */
        val DESFECHOS_POSITIVOS = setOf(
            TipoEvento.STEP_COMPLETED,
            TipoEvento.STEP_MINIMAL,
            TipoEvento.STEP_SUBSTITUTED,
        )

        /** Todos os desfechos de passo — a ausência deles após STEP_PRESENTED deriva "não iniciada". */
        val DESFECHOS_DE_PASSO = DESFECHOS_POSITIVOS + setOf(
            TipoEvento.STEP_POSTPONED,
            TipoEvento.STEP_SKIPPED,
        )

        /** Eventos que encerram a latência do 1º passo (inclui STEP_STARTED de passos TIMER). */
        private val EVENTOS_DE_REACAO = DESFECHOS_DE_PASSO + TipoEvento.STEP_STARTED

        /** Mediana de durações; média das duas centrais quando a contagem é par. */
        internal fun mediana(duracoes: List<Duration>): Duration? {
            if (duracoes.isEmpty()) return null
            val ordenadas = duracoes.sorted()
            val meio = ordenadas.size / 2
            return if (ordenadas.size % 2 == 1) {
                ordenadas[meio]
            } else {
                ordenadas[meio - 1].plus(ordenadas[meio]).dividedBy(2)
            }
        }
    }
}
