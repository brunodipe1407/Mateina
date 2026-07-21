package br.com.mateina.ui.confianca

import android.app.NotificationManager
import android.content.Context
import android.nfc.NfcAdapter
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mateina.alarm.AlarmScheduler
import br.com.mateina.data.PreferenciasDoApp
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * T1 — Checklist de confiança (seção 5.4). Confiança no alarme é requisito
 * existencial: uma falha com atraso real mata o app no mesmo dia.
 */
@HiltViewModel
class ChecklistConfiancaViewModel @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val scheduler: AlarmScheduler,
    private val preferencias: PreferenciasDoApp,
) : ViewModel() {

    data class Status(
        val notificacoesOk: Boolean = false,
        val alarmeExatoOk: Boolean = false,
        val telaCheiaOk: Boolean = false,
        val bateriaOk: Boolean = false,
        val nfcDisponivel: Boolean = false,
        val testeAgendado: Boolean = false,
    )

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status.asStateFlow()

    fun atualizarStatus() {
        val notificacoes = NotificationManagerCompat.from(contexto).areNotificationsEnabled()
        val telaCheia = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val gerenciador = contexto.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            gerenciador.canUseFullScreenIntent()
        } else {
            true
        }
        val energia = contexto.getSystemService(Context.POWER_SERVICE) as PowerManager
        _status.value = _status.value.copy(
            notificacoesOk = notificacoes,
            alarmeExatoOk = scheduler.podeAgendarExato(),
            telaCheiaOk = telaCheia,
            bateriaOk = energia.isIgnoringBatteryOptimizations(contexto.packageName),
            nfcDisponivel = NfcAdapter.getDefaultAdapter(contexto) != null,
        )
    }

    /** Dispara o fluxo completo em ~10 segundos, incluindo a leitura da tag (seção 5.4). */
    fun testarAlarme() {
        viewModelScope.launch {
            scheduler.agendarTeste(10)
            _status.value = _status.value.copy(testeAgendado = true)
        }
    }

    fun concluir() {
        viewModelScope.launch { preferencias.marcarChecklistConcluido() }
    }
}
