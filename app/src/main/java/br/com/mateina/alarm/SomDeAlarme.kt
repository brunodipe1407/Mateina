package br.com.mateina.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager

/**
 * Som contínuo do despertador com USAGE_ALARM (seção 5.1): fura o modo
 * silencioso e o DND-com-alarmes-permitidos. Reproduzido pela própria
 * AlarmActivity em primeiro plano; o serviço de segurança é decisão
 * adiada para depois do teste em aparelho físico.
 */
class SomDeAlarme {

    private var player: MediaPlayer? = null

    fun tocar(contexto: Context) {
        if (player != null) return
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: return
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(contexto, uri)
                isLooping = true
                prepare()
                start()
            }
        }.getOrNull() // sem som ainda há tela, NFC e rota de fuga
    }

    fun parar() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }
}
