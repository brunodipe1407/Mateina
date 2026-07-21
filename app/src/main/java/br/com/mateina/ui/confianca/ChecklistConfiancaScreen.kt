package br.com.mateina.ui.confianca

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mateina.R

/**
 * T1 — onboarding do alarme confiável (seção 5.4). Cada item mostra o estado
 * atual e leva direto à tela do sistema que resolve.
 */
@Composable
fun ChecklistConfiancaScreen(
    aoAbrirGravarTag: () -> Unit,
    aoConcluir: () -> Unit,
    viewModel: ChecklistConfiancaViewModel = hiltViewModel(),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val donoDoCiclo = LocalLifecycleOwner.current

    // Reavalia as permissões sempre que a pessoa volta das telas do sistema.
    DisposableEffect(donoDoCiclo) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) viewModel.atualizarStatus()
        }
        donoDoCiclo.lifecycle.addObserver(observador)
        onDispose { donoDoCiclo.lifecycle.removeObserver(observador) }
    }

    val pedirNotificacao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.atualizarStatus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.confianca_titulo),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.confianca_subtitulo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ItemDoChecklist(
            titulo = stringResource(R.string.confianca_notificacoes),
            descricao = stringResource(R.string.confianca_notificacoes_desc),
            ok = status.notificacoesOk,
            rotuloAcao = stringResource(R.string.confianca_permitir),
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                abrir(
                    contexto,
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName),
                )
            }
        }

        ItemDoChecklist(
            titulo = stringResource(R.string.confianca_alarme_exato),
            descricao = stringResource(R.string.confianca_alarme_exato_desc),
            ok = status.alarmeExatoOk,
            rotuloAcao = stringResource(R.string.confianca_permitir),
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                abrir(
                    contexto,
                    Intent(AlarmManager.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        .setData(Uri.parse("package:${contexto.packageName}")),
                )
            }
        }

        ItemDoChecklist(
            titulo = stringResource(R.string.confianca_tela_cheia),
            descricao = stringResource(R.string.confianca_tela_cheia_desc),
            ok = status.telaCheiaOk,
            rotuloAcao = stringResource(R.string.confianca_permitir),
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                abrir(
                    contexto,
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                        .setData(Uri.parse("package:${contexto.packageName}")),
                )
            }
        }

        ItemDoChecklist(
            titulo = stringResource(R.string.confianca_bateria),
            descricao = stringResource(R.string.confianca_bateria_desc),
            ok = status.bateriaOk,
            rotuloAcao = stringResource(R.string.confianca_permitir),
        ) {
            abrir(
                contexto,
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:${contexto.packageName}")),
            )
        }

        ItemDoChecklist(
            titulo = stringResource(R.string.confianca_tag),
            descricao = stringResource(
                if (status.nfcDisponivel) R.string.confianca_tag_desc else R.string.confianca_tag_sem_nfc,
            ),
            ok = false,
            mostrarStatus = false,
            rotuloAcao = stringResource(R.string.confianca_gravar_tag),
            acaoHabilitada = status.nfcDisponivel,
            aoAgir = aoAbrirGravarTag,
        )

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.confianca_teste_titulo),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.confianca_teste_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = viewModel::testarAlarme, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.confianca_testar_agora))
                }
                if (status.testeAgendado) {
                    Text(
                        text = stringResource(R.string.confianca_teste_agendado),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.confianca_despertador_antigo),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = {
                viewModel.concluir()
                aoConcluir()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(stringResource(R.string.confianca_concluir)) }
    }
}

@Composable
private fun ItemDoChecklist(
    titulo: String,
    descricao: String,
    ok: Boolean,
    rotuloAcao: String,
    mostrarStatus: Boolean = true,
    acaoHabilitada: Boolean = true,
    aoAgir: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                Text(
                    descricao,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (mostrarStatus && ok) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = stringResource(R.string.confianca_ok),
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                TextButton(onClick = aoAgir, enabled = acaoHabilitada) { Text(rotuloAcao) }
            }
        }
    }
}

private fun abrir(contexto: Context, intent: Intent) {
    runCatching { contexto.startActivity(intent) }
}
