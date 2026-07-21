package br.com.mateina.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Re-registro dos alarmes após reinicialização e atualização do app
 * (seção 5.3): AlarmManager perde tudo no reboot.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var scheduler: AlarmScheduler

    override fun onReceive(contexto: Context, intent: Intent) {
        val acao = intent.action
        if (acao != Intent.ACTION_BOOT_COMPLETED && acao != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                scheduler.reagendarProximo()
            } finally {
                pendente.finish()
            }
        }
    }
}
