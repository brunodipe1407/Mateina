package br.com.mateina.ui.alarme

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.mateina.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FORMATO_DE_HORA = DateTimeFormatter.ofPattern("HH:mm")
private const val SEGUNDOS_DA_ROTA_DE_FUGA = 15

/**
 * Conteúdo da AlarmActivity (T3): hora, instrução da tag e rota de fuga.
 * Nenhum botão de soneca — a mecânica da tag substitui o problema que a
 * soneca fingia resolver (seção 5.3).
 */
@Composable
fun TelaDeAlarme(
    ehTeste: Boolean,
    aoEscapar: () -> Unit,
) {
    var hora by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            hora = LocalTime.now()
            delay(1_000)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (ehTeste) {
                Text(
                    text = stringResource(R.string.alarme_rotulo_teste),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = hora.format(FORMATO_DE_HORA),
                    style = MaterialTheme.typography.displayLarge,
                )
                Text(
                    text = stringResource(R.string.alarme_instrucao_tag),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }
            BotaoDeFuga(aoEscapar)
        }
    }
}

/**
 * Rota de fuga (ADR-04): segurar por 15 segundos silencia em qualquer
 * circunstância. Solta antes da hora? A contagem simplesmente recomeça.
 */
@Composable
private fun BotaoDeFuga(aoEscapar: () -> Unit) {
    var progresso by remember { mutableFloatStateOf(0f) }
    val escopo = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val contagem = escopo.launch {
                            val passos = SEGUNDOS_DA_ROTA_DE_FUGA * 10
                            for (i in 1..passos) {
                                delay(100)
                                progresso = i.toFloat() / passos
                            }
                            aoEscapar()
                        }
                        tryAwaitRelease()
                        contagem.cancel()
                        progresso = 0f
                    },
                )
            }
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.alarme_rota_de_fuga),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (progresso > 0f) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progresso },
                modifier = Modifier.fillMaxWidth().height(6.dp),
            )
        }
    }
}
