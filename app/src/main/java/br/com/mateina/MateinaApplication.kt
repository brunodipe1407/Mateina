package br.com.mateina

import android.app.Application
import br.com.mateina.alarm.AlarmScheduler
import br.com.mateina.data.SemeadorDeRotinas
import br.com.mateina.notif.CanaisDeNotificacao
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class MateinaApplication : Application() {

    @Inject
    lateinit var semeador: SemeadorDeRotinas

    @Inject
    lateinit var scheduler: AlarmScheduler

    @Inject
    lateinit var escopoDoApp: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        CanaisDeNotificacao.criar(this)
        escopoDoApp.launch {
            semeador.garantirRotinasSeed()
            scheduler.reagendarProximo()
        }
    }
}
