package br.com.mateina.notif

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/**
 * Canais de notificação (seção 6). No Sprint 2 existe só o canal do alarme;
 * os demais (rotina da manhã, preparar o amanhã, medicamentos) chegam com
 * as respectivas features.
 *
 * O canal do alarme é SILENCIOSO de propósito: quem toca o som é a própria
 * AlarmActivity, com atributos USAGE_ALARM (seção 5.1) — canal com som
 * duplicaria o áudio.
 */
object CanaisDeNotificacao {

    const val CANAL_ALARME = "alarme"

    fun criar(contexto: Context) {
        val gerenciador = contexto.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarme = NotificationChannel(
            CANAL_ALARME,
            "Alarme",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Despertador em tela cheia"
            setSound(null, null)
            enableVibration(false)
            setBypassDnd(true)
        }
        gerenciador.createNotificationChannel(alarme)
    }
}
