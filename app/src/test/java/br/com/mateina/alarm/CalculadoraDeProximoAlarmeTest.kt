package br.com.mateina.alarm

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculadoraDeProximoAlarmeTest {

    private val zona = ZoneId.of("America/Sao_Paulo")
    private val segunda: LocalDate = LocalDate.of(2026, 7, 6) // segunda-feira

    private fun em(dia: LocalDate, hora: LocalTime): ZonedDateTime =
        ZonedDateTime.of(dia, hora, zona)

    @Test
    fun `sem horarios configurados retorna nulo`() {
        assertNull(
            CalculadoraDeProximoAlarme.proximoDisparo(
                em(segunda, LocalTime.of(7, 0)),
                emptyMap(),
            ),
        )
    }

    @Test
    fun `dispara no mesmo dia quando a hora ainda esta no futuro`() {
        val proximo = CalculadoraDeProximoAlarme.proximoDisparo(
            em(segunda, LocalTime.of(5, 0)),
            mapOf(DayOfWeek.MONDAY to LocalTime.of(6, 45)),
        )
        assertEquals(em(segunda, LocalTime.of(6, 45)), proximo)
    }

    @Test
    fun `passa ao proximo dia habilitado quando a hora de hoje ja passou`() {
        val proximo = CalculadoraDeProximoAlarme.proximoDisparo(
            em(segunda, LocalTime.of(7, 0)),
            mapOf(
                DayOfWeek.MONDAY to LocalTime.of(6, 45),
                DayOfWeek.TUESDAY to LocalTime.of(6, 30),
            ),
        )
        assertEquals(em(segunda.plusDays(1), LocalTime.of(6, 30)), proximo)
    }

    @Test
    fun `horario exatamente agora vai para a proxima ocorrencia`() {
        val proximo = CalculadoraDeProximoAlarme.proximoDisparo(
            em(segunda, LocalTime.of(6, 45)),
            mapOf(DayOfWeek.MONDAY to LocalTime.of(6, 45)),
        )
        assertEquals(em(segunda.plusDays(7), LocalTime.of(6, 45)), proximo)
    }

    @Test
    fun `pula os dias sem alarme configurado`() {
        val proximo = CalculadoraDeProximoAlarme.proximoDisparo(
            em(segunda, LocalTime.of(8, 0)),
            mapOf(DayOfWeek.SATURDAY to LocalTime.of(8, 30)),
        )
        assertEquals(em(LocalDate.of(2026, 7, 11), LocalTime.of(8, 30)), proximo)
    }
}
