package br.com.mateina.data.model

import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Conteúdo da coluna routine_template.horarios (seção 8.2).
 * Horários independentes por dia da semana (seção 5.3); a janela de início
 * alimenta o indicador 3 e a oferta de resgate (Sprint 3).
 *
 * Horas em texto "HH:mm"; dias com o nome de [DayOfWeek].
 */
@Serializable
data class ConfiguracaoDeHorarios(
    val alarmes: Map<String, String> = emptyMap(),
    val janelaInicio: String? = null,
    val janelaFim: String? = null,
) {
    fun alarmesPorDia(): Map<DayOfWeek, LocalTime> = alarmes.mapNotNull { (dia, hora) ->
        val diaValido = runCatching { DayOfWeek.valueOf(dia) }.getOrNull() ?: return@mapNotNull null
        val horaValida = runCatching { LocalTime.parse(hora) }.getOrNull() ?: return@mapNotNull null
        diaValido to horaValida
    }.toMap()

    fun comAlarme(dia: DayOfWeek, hora: LocalTime?): ConfiguracaoDeHorarios = copy(
        alarmes = if (hora == null) alarmes - dia.name else alarmes + (dia.name to FORMATO.format(hora)),
    )

    companion object {
        private val FORMATO = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
        val VAZIA = ConfiguracaoDeHorarios()
    }
}

/** Codifica/decodifica a coluna horarios. Texto inválido vira configuração vazia, nunca crash. */
object HorariosJson {
    private val json = Json { ignoreUnknownKeys = true }

    fun codificar(config: ConfiguracaoDeHorarios): String =
        json.encodeToString(ConfiguracaoDeHorarios.serializer(), config)

    fun decodificar(texto: String?): ConfiguracaoDeHorarios =
        texto?.let { runCatching { json.decodeFromString(ConfiguracaoDeHorarios.serializer(), it) }.getOrNull() }
            ?: ConfiguracaoDeHorarios.VAZIA
}
