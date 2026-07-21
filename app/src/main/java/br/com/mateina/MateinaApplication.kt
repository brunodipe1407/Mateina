package br.com.mateina

import android.app.Application
import br.com.mateina.data.SemeadorDeRotinas
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class MateinaApplication : Application() {

    @Inject
    lateinit var semeador: SemeadorDeRotinas

    private val escopoDoApp = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        escopoDoApp.launch { semeador.garantirRotinasSeed() }
    }
}
