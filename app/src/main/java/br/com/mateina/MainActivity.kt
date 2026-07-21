package br.com.mateina

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import br.com.mateina.ui.navigation.MateinaApp
import br.com.mateina.ui.theme.MateinaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val destinoExterno = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        destinoExterno.value = extrairDestino(intent)
        setContent {
            MateinaTheme {
                MateinaApp(
                    destinoExterno = destinoExterno.value,
                    aoConsumirDestino = { destinoExterno.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extrairDestino(intent)?.let { destinoExterno.value = it }
    }

    /**
     * Dois gatilhos externos abrem telas específicas: a AlarmActivity após a
     * tag calar o alarme, e a própria tag NFC com o app fechado (ADR-03).
     */
    private fun extrairDestino(intent: Intent?): String? = when {
        intent?.getStringExtra(EXTRA_DESTINO) != null -> intent.getStringExtra(EXTRA_DESTINO)
        intent?.action == NfcAdapter.ACTION_NDEF_DISCOVERED -> "execucao/MANHA?origem=NFC"
        else -> null
    }

    companion object {
        const val EXTRA_DESTINO = "destino"
    }
}
