package br.com.mateina.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import br.com.mateina.MainActivity
import br.com.mateina.data.EventLogger
import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.model.ChavePayload
import br.com.mateina.data.model.HorariosJson
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.data.model.TipoRotina
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agendamento do despertador com AlarmManager.setAlarmClock() (seção 5.1):
 * isento de Doze, ícone de alarme no status bar, semanticamente correto.
 * setAlarmClock é de disparo único — o AlarmReceiver reagenda o seguinte.
 */
@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val rotinasDao: RoutineTemplateDao,
    private val eventLogger: EventLogger,
    private val relogio: Clock,
) {
    private val alarmManager: AlarmManager
        get() = contexto.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Android 12/12L pede a permissão especial; 13+ usa USE_EXACT_ALARM (seção 5.4). */
    fun podeAgendarExato(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /** Reagenda o próximo disparo a partir dos horários da rotina da manhã. */
    suspend fun reagendarProximo() {
        if (!podeAgendarExato()) return
        val rotina = rotinasDao.ativasPorTipo(TipoRotina.MANHA).firstOrNull() ?: return
        val alarmes = HorariosJson.decodificar(rotina.horarios).alarmesPorDia()
        val proximo = CalculadoraDeProximoAlarme.proximoDisparo(ZonedDateTime.now(relogio), alarmes)
        if (proximo == null) {
            cancelar()
            return
        }
        agendarEm(proximo.toInstant().toEpochMilli(), ehTeste = false)
        eventLogger.registrar(
            tipo = TipoEvento.ALARM_SCHEDULED,
            routineTemplateId = rotina.id,
            payload = mapOf(ChavePayload.HORARIO to FORMATO_ISO.format(proximo)),
        )
    }

    /** Botão "Testar alarme agora" do checklist de confiança: dispara em [segundos]. */
    suspend fun agendarTeste(segundos: Long = 10) {
        if (!podeAgendarExato()) return
        val quando = relogio.instant().plusSeconds(segundos).toEpochMilli()
        agendarEm(quando, ehTeste = true)
        eventLogger.registrar(
            tipo = TipoEvento.ALARM_SCHEDULED,
            payload = mapOf(ChavePayload.TESTE to "true"),
        )
    }

    fun cancelar() {
        alarmManager.cancel(intentDeDisparo(ehTeste = false))
    }

    private fun agendarEm(epochMillis: Long, ehTeste: Boolean) {
        val mostrar = PendingIntent.getActivity(
            contexto,
            CODIGO_MOSTRAR,
            Intent(contexto, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(epochMillis, mostrar),
            intentDeDisparo(ehTeste),
        )
    }

    private fun intentDeDisparo(ehTeste: Boolean): PendingIntent = PendingIntent.getBroadcast(
        contexto,
        CODIGO_DISPARO,
        Intent(contexto, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_TESTE, ehTeste),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val CODIGO_DISPARO = 1001
        const val CODIGO_MOSTRAR = 1002
        val FORMATO_ISO: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME
    }
}
