package br.com.mateina.alarm

import android.app.KeyguardManager
import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.app.NotificationManagerCompat
import br.com.mateina.MainActivity
import br.com.mateina.data.EventLogger
import br.com.mateina.data.model.ChavePayload
import br.com.mateina.data.model.TipoEvento
import br.com.mateina.nfc.TagMateina
import br.com.mateina.ui.alarme.TelaDeAlarme
import br.com.mateina.ui.theme.MateinaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * T3 — acordar. Tela cheia sobre o bloqueio; o som só cala com a tag NFC
 * (que já abre a rotina — sem janela para o feed, seção 5.1) ou com a rota
 * de fuga de 15 segundos (ADR-04). Sem soneca (seção 5.3).
 */
@AndroidEntryPoint
class AlarmActivity : ComponentActivity() {

    @Inject
    lateinit var eventLogger: EventLogger

    @Inject
    lateinit var escopoDoApp: CoroutineScope

    private val som = SomDeAlarme()
    private var encerrado = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configurarSobreATelaBloqueada()
        som.tocar(this)
        val ehTeste = intent.getBooleanExtra(AlarmReceiver.EXTRA_TESTE, false)
        setContent {
            MateinaTheme {
                TelaDeAlarme(
                    ehTeste = ehTeste,
                    aoEscapar = ::silenciarPorEscape,
                )
            }
        }
    }

    private fun configurarSobreATelaBloqueada() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onStart() {
        super.onStart()
        ativarLeituraNfc()
    }

    override fun onStop() {
        desativarLeituraNfc()
        super.onStop()
    }

    override fun onDestroy() {
        som.parar()
        super.onDestroy()
    }

    private fun ativarLeituraNfc() {
        val adaptador = NfcAdapter.getDefaultAdapter(this) ?: return
        adaptador.enableReaderMode(
            this,
            { tag ->
                if (TagMateina.ehTagDoApp(tag)) {
                    runOnUiThread { silenciarPorNfc() }
                }
            },
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V,
            null,
        )
    }

    private fun desativarLeituraNfc() {
        NfcAdapter.getDefaultAdapter(this)?.disableReaderMode(this)
    }

    /** Tag lida: cala o som E abre a rotina da manhã imediatamente (ADR-03). */
    private fun silenciarPorNfc() {
        if (encerrado) return
        encerrado = true
        pararSomENotificacao()
        registrar(TipoEvento.ALARM_DISMISSED_NFC)
        abrirRotinaDaManha()
    }

    /** Rota de fuga (inegociável, ADR-04): silencia de vez, sem julgamento. Não é soneca. */
    private fun silenciarPorEscape() {
        if (encerrado) return
        encerrado = true
        pararSomENotificacao()
        registrar(TipoEvento.ALARM_DISMISSED_ESCAPE)
        finish()
    }

    private fun pararSomENotificacao() {
        som.parar()
        NotificationManagerCompat.from(this).cancel(AlarmReceiver.ID_NOTIFICACAO_ALARME)
    }

    private fun abrirRotinaDaManha() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        val abrir = {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(MainActivity.EXTRA_DESTINO, "execucao/MANHA?origem=ALARME"),
            )
            finish()
        }
        if (keyguard?.isKeyguardLocked == true) {
            // Plano registrado na seção 10.4: se o desbloqueio for cancelado,
            // a rotina fica a um toque de distância — sem cobrança.
            keyguard.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() = abrir()
                    override fun onDismissCancelled() = finish()
                    override fun onDismissError() = abrir()
                },
            )
        } else {
            abrir()
        }
    }

    private fun registrar(tipo: TipoEvento) {
        val ehTeste = intent.getBooleanExtra(AlarmReceiver.EXTRA_TESTE, false)
        escopoDoApp.launch {
            eventLogger.registrar(
                tipo = tipo,
                payload = if (ehTeste) mapOf(ChavePayload.TESTE to "true") else emptyMap(),
            )
        }
    }
}
