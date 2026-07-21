package br.com.mateina.analytics

import br.com.mateina.data.model.ChavePayload
import br.com.mateina.data.model.ModoExecucao
import br.com.mateina.data.model.OrigemInicio
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Fábrica de cenários sintéticos para os testes do dicionário de indicadores.
 * Gera eventos exatamente como o EventLogger os gravaria em uso real.
 */
class ConstrutorDeCenario(private val zona: ZoneId) {

    private val eventos = mutableListOf<EventoRegistro>()
    private var contadorDeInstancias = 0

    fun novaInstancia(): String = "instancia-${++contadorDeInstancias}"

    fun em(dia: LocalDate, hora: String): Instant =
        LocalDateTime.of(dia, LocalTime.parse(hora)).atZone(zona).toInstant()

    fun construir(): List<EventoRegistro> = eventos.toList()

    fun inicioDeRotina(
        dia: LocalDate,
        hora: String = "07:00",
        tipoRotina: TipoRotina = TipoRotina.MANHA,
        modo: ModoExecucao = ModoExecucao.NORMAL,
        origem: OrigemInicio = OrigemInicio.ALARME,
        instancia: String = novaInstancia(),
    ): String {
        eventos += EventoRegistro(
            timestamp = em(dia, hora),
            tipo = TipoEvento.ROUTINE_STARTED,
            routineInstanceId = instancia,
            payload = mapOf(
                ChavePayload.TIPO_ROTINA to tipoRotina.name,
                ChavePayload.MODO to modo.name,
                ChavePayload.ORIGEM to origem.name,
            ),
        )
        return instancia
    }

    fun passoApresentado(
        dia: LocalDate,
        hora: String,
        instancia: String,
        passo: Long,
        tipoPasso: TipoPasso = TipoPasso.SIMPLES,
    ) = eventoDePasso(TipoEvento.STEP_PRESENTED, dia, hora, instancia, passo, modo = null, tipoPasso)

    /** STEP_STARTED — somente passos TIMER (ADR-06). */
    fun passoIniciado(
        dia: LocalDate,
        hora: String,
        instancia: String,
        passo: Long,
    ) = eventoDePasso(TipoEvento.STEP_STARTED, dia, hora, instancia, passo, modo = null, TipoPasso.TIMER)

    fun passoConcluido(
        dia: LocalDate,
        hora: String,
        instancia: String = novaInstancia(),
        passo: Long = 1,
        modo: ModoExecucao = ModoExecucao.NORMAL,
        tipoPasso: TipoPasso = TipoPasso.SIMPLES,
    ) = eventoDePasso(TipoEvento.STEP_COMPLETED, dia, hora, instancia, passo, modo, tipoPasso)

    fun passoMinimo(
        dia: LocalDate,
        hora: String,
        instancia: String = novaInstancia(),
        passo: Long = 1,
        modo: ModoExecucao = ModoExecucao.NORMAL,
        tipoPasso: TipoPasso = TipoPasso.SIMPLES,
    ) = eventoDePasso(TipoEvento.STEP_MINIMAL, dia, hora, instancia, passo, modo, tipoPasso)

    fun passoSubstituido(
        dia: LocalDate,
        hora: String,
        instancia: String = novaInstancia(),
        passo: Long = 1,
        modo: ModoExecucao = ModoExecucao.NORMAL,
    ) = eventoDePasso(TipoEvento.STEP_SUBSTITUTED, dia, hora, instancia, passo, modo, TipoPasso.SIMPLES)

    fun passoAdiado(
        dia: LocalDate,
        hora: String,
        instancia: String = novaInstancia(),
        passo: Long = 1,
        modo: ModoExecucao = ModoExecucao.NORMAL,
        tipoPasso: TipoPasso = TipoPasso.SIMPLES,
    ) = eventoDePasso(TipoEvento.STEP_POSTPONED, dia, hora, instancia, passo, modo, tipoPasso)

    fun passoPulado(
        dia: LocalDate,
        hora: String,
        instancia: String = novaInstancia(),
        passo: Long = 1,
        modo: ModoExecucao = ModoExecucao.NORMAL,
        tipoPasso: TipoPasso = TipoPasso.SIMPLES,
    ) = eventoDePasso(TipoEvento.STEP_SKIPPED, dia, hora, instancia, passo, modo, tipoPasso)

    fun resgateOferecido(dia: LocalDate, hora: String = "10:00") {
        eventos += EventoRegistro(em(dia, hora), TipoEvento.RESCUE_OFFERED)
    }

    fun resgateAceito(dia: LocalDate, hora: String = "10:05") {
        eventos += EventoRegistro(em(dia, hora), TipoEvento.RESCUE_ACCEPTED)
    }

    private fun eventoDePasso(
        tipo: TipoEvento,
        dia: LocalDate,
        hora: String,
        instancia: String,
        passo: Long,
        modo: ModoExecucao?,
        tipoPasso: TipoPasso,
    ) {
        eventos += EventoRegistro(
            timestamp = em(dia, hora),
            tipo = tipo,
            routineInstanceId = instancia,
            stepTemplateId = passo,
            payload = buildMap {
                put(ChavePayload.TIPO_PASSO, tipoPasso.name)
                if (modo != null) put(ChavePayload.MODO, modo.name)
            },
        )
    }
}
