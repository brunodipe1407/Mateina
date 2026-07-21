package br.com.mateina.ui.alarmeconfig

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mateina.R
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val FORMATO = DateTimeFormatter.ofPattern("HH:mm")
private val LOCAL_PT = Locale("pt", "BR")
private val HORA_PADRAO: LocalTime = LocalTime.of(6, 45)

/** Configuração do despertador (seção 5.3) e da janela de início (indicador 3). */
@Composable
fun AlarmeConfigScreen(
    aoVoltar: () -> Unit,
    viewModel: AlarmeConfigViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    fun escolherHora(inicial: LocalTime?, aoEscolher: (LocalTime) -> Unit) {
        val base = inicial ?: HORA_PADRAO
        TimePickerDialog(
            contexto,
            { _, hora, minuto -> aoEscolher(LocalTime.of(hora, minuto)) },
            base.hour,
            base.minute,
            true,
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = aoVoltar) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.acao_voltar),
                )
            }
            Text(
                text = stringResource(R.string.alarme_config_titulo),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        if (estado.carregando) {
            CircularProgressIndicator(Modifier.padding(24.dp))
            return@Column
        }

        Text(
            text = stringResource(R.string.alarme_config_subtitulo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )

        DayOfWeek.entries.forEach { dia ->
            val hora = estado.alarmes[dia]
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dia.getDisplayName(TextStyle.FULL, LOCAL_PT)
                        .replaceFirstChar { it.uppercase(LOCAL_PT) },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                TextButton(
                    onClick = { escolherHora(hora) { nova -> viewModel.definirAlarme(dia, nova) } },
                    enabled = hora != null,
                ) { Text(hora?.format(FORMATO) ?: stringResource(R.string.alarme_config_sem_horario)) }
                Switch(
                    checked = hora != null,
                    onCheckedChange = { ligado ->
                        viewModel.definirAlarme(dia, if (ligado) HORA_PADRAO else null)
                    },
                )
            }
        }

        Text(
            text = stringResource(R.string.alarme_config_janela),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            text = stringResource(R.string.alarme_config_janela_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { escolherHora(estado.janelaInicio, viewModel::definirJanelaInicio) }) {
                Text(
                    estado.janelaInicio?.format(FORMATO)
                        ?: stringResource(R.string.alarme_config_janela_inicio),
                )
            }
            Text(stringResource(R.string.alarme_config_ate))
            TextButton(onClick = { escolherHora(estado.janelaFim, viewModel::definirJanelaFim) }) {
                Text(
                    estado.janelaFim?.format(FORMATO)
                        ?: stringResource(R.string.alarme_config_janela_fim),
                )
            }
        }

        Button(
            onClick = viewModel::salvar,
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 8.dp),
        ) { Text(stringResource(R.string.acao_salvar)) }

        if (estado.salvo) {
            Text(
                text = stringResource(R.string.alarme_config_salvo),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}
