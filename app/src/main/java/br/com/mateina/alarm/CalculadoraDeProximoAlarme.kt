package br.com.mateina.alarm

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Cálculo puro do próximo disparo do despertador a partir dos horários por
 * dia da semana (seção 5.3). Sem Android, sem IO — coberto por teste unitário.
 */
object CalculadoraDeProximoAlarme {

    /**
     * Primeiro instante estritamente FUTURO em que há alarme configurado,
     * olhando de hoje até os próximos 7 dias. Null quando nada está configurado.
     */
    fun proximoDisparo(
        agora: ZonedDateTime,
        alarmes: Map<DayOfWeek, LocalTime>,
    ): ZonedDateTime? {
        if (alarmes.isEmpty()) return null
        for (deslocamento in 0L..7L) {
            val data = agora.toLocalDate().plusDays(deslocamento)
            val hora = alarmes[data.dayOfWeek] ?: continue
            val candidato = ZonedDateTime.of(data, hora, agora.zone)
            if (candidato.isAfter(agora)) return candidato
        }
        return null
    }
}
