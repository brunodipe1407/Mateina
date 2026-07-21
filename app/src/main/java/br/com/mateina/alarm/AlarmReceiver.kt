package br.com.mateina.alarm

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.mateina.R
import br.com.mateina.data.EventLogger
import br.com.mateina.data.model.ChavePayload
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.notif.CanaisDeNotificacao
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Disparo do despertador (seção 5.1): notificação com full-screen intent que
 * leva à AlarmActivity sobre a tela bloqueada. Reagenda o próximo disparo
 * (setAlarmClock é de tiro único) e registra ALARM_FIRED.
 */
@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var eventLogger: EventLogger

    @Inject
    lateinit var scheduler: AlarmScheduler

    override fun onReceive(contexto: Context, intent: Intent) {
        val ehTeste = intent.getBooleanExtra(EXTRA_TESTE, false)
        mostrarNotificacaoDeTelaCheia(contexto, ehTeste)

        val pendente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                eventLogger.registrar(
                    tipo = TipoEvento.ALARM_FIRED,
                    payload = if (ehTeste) mapOf(ChavePayload.TESTE to "true") else emptyMap(),
                )
                if (!ehTeste) scheduler.reagendarProximo()
            } finally {
                pendente.finish()
            }
        }
    }

    private fun mostrarNotificacaoDeTelaCheia(contexto: Context, ehTeste: Boolean) {
        val abrirAlarme = PendingIntent.getActivity(
            contexto,
            CODIGO_TELA_CHEIA,
            Intent(contexto, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_TESTE, ehTeste),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notificacao = NotificationCompat.Builder(contexto, CanaisDeNotificacao.CANAL_ALARME)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(contexto.getString(R.string.alarme_notificacao_titulo))
            .setContentText(contexto.getString(R.string.alarme_notificacao_texto))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(abrirAlarme)
            .setFullScreenIntent(abrirAlarme, true)
            .build()
        runCatching {
            NotificationManagerCompat.from(contexto).notify(ID_NOTIFICACAO_ALARME, notificacao)
        }
    }

    companion object {
        const val EXTRA_TESTE = "teste"
        const val ID_NOTIFICACAO_ALARME = 2001
        private const val CODIGO_TELA_CHEIA = 1003
    }
}
