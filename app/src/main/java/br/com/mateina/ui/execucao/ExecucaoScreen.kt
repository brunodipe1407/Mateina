package br.com.mateina.ui.execucao

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mateina.R
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina

/**
 * Tela imersiva de execução (T4), com o passo TIMER (T5), o checklist de
 * saída (T6) e a celebração (T7) como estados do mesmo fluxo.
 * Uma decisão por tela; a lista completa nunca aparece (princípio 1).
 */
@Composable
fun ExecucaoScreen(
    aoVoltar: () -> Unit,
    viewModel: ExecucaoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    BackHandler { viewModel.aoSair() }

    when (val tela = estado) {
        is TelaExecucao.Carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is TelaExecucao.SemRotina -> Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.execucao_sem_rotina), textAlign = TextAlign.Center)
            OutlinedButton(onClick = aoVoltar) { Text(stringResource(R.string.acao_voltar)) }
        }

        is TelaExecucao.Passo -> TelaDePasso(tela, viewModel)

        is TelaExecucao.Celebracao -> TelaDeCelebracao(tela, aoVoltar)

        is TelaExecucao.Encerrada -> LaunchedEffect(Unit) { aoVoltar() }
    }
}

@Composable
private fun TelaDePasso(tela: TelaExecucao.Passo, viewModel: ExecucaoViewModel) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        // Topo: indicador discreto "3 de 7" + saída sem julgamento.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.execucao_indicador, tela.indice, tela.total),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::aoSair) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.acao_sair),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Centro: o passo atual — título com verbo e duração aproximada.
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = tela.titulo,
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = tela.duracaoTexto,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (tela.tipoPasso) {
                TipoPasso.TIMER -> tela.timer?.let { BlocoDoTimer(it, viewModel) }
                TipoPasso.CHECKLIST_SAIDA -> BlocoDoChecklist(tela, viewModel)
                else -> Unit
            }
        }

        // Base: prévia discreta, ação primária e ações secundárias.
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tela.tituloProximo != null) {
                Text(
                    text = stringResource(R.string.execucao_proximo, tela.tituloProximo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
            }

            val timer = tela.timer
            when {
                tela.tipoPasso == TipoPasso.TIMER && timer != null && timer.aguardandoEscolha -> {
                    Text(
                        text = stringResource(R.string.timer_meta_concluida),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = viewModel::aoEncerrarTimer,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) { Text(stringResource(R.string.acao_encerrar)) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = viewModel::aoEstenderTimer,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.acao_mais_tres_minutos)) }
                }

                tela.tipoPasso == TipoPasso.TIMER && timer != null && timer.rodando -> {
                    TextButton(onClick = viewModel::aoPararTimerCedo) {
                        Text(stringResource(R.string.acao_parar_por_agora))
                    }
                }

                tela.tipoPasso == TipoPasso.TIMER -> {
                    Button(
                        onClick = viewModel::aoIniciarTimer,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) { Text(stringResource(R.string.acao_iniciar)) }
                    LinhaDeAcoesSecundarias(tela, viewModel)
                }

                else -> {
                    Button(
                        onClick = viewModel::aoConcluir,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) { Text(stringResource(R.string.acao_concluir)) }
                    LinhaDeAcoesSecundarias(tela, viewModel)
                }
            }
        }
    }
}

@Composable
private fun LinhaDeAcoesSecundarias(tela: TelaExecucao.Passo, viewModel: ExecucaoViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(onClick = viewModel::aoConcluirVersaoMinima) {
            Text(stringResource(R.string.acao_versao_minima))
        }
        TextButton(onClick = viewModel::aoAdiar) { Text(stringResource(R.string.acao_adiar)) }
        TextButton(onClick = viewModel::aoPular) { Text(stringResource(R.string.acao_pular)) }
    }
    if (tela.textoVersaoMinima != null) {
        Text(
            text = stringResource(R.string.execucao_dica_minima, tela.textoVersaoMinima),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BlocoDoTimer(timer: EstadoTimer, viewModel: ExecucaoViewModel) {
    val minutos = timer.restanteSeg / 60
    val segundos = timer.restanteSeg % 60
    Text(
        text = "%d:%02d".format(minutos, segundos),
        style = MaterialTheme.typography.displayMedium,
    )
    // Barra que esvazia conforme o tempo passa (T5).
    LinearProgressIndicator(
        progress = { if (timer.metaSeg == 0) 0f else timer.restanteSeg.toFloat() / timer.metaSeg },
        modifier = Modifier.fillMaxWidth().height(8.dp),
    )
}

@Composable
private fun BlocoDoChecklist(tela: TelaExecucao.Passo, viewModel: ExecucaoViewModel) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        tela.itensChecklist.forEachIndexed { indice, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = item.marcado,
                    onCheckedChange = { viewModel.aoAlternarItem(indice) },
                )
                Text(item.nome, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun TelaDeCelebracao(tela: TelaExecucao.Celebracao, aoVoltar: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                if (tela.tipoRotina == TipoRotina.MANHA) {
                    R.string.celebracao_manha
                } else {
                    R.string.celebracao_noite
                },
            ),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.celebracao_horario, tela.horaConclusao),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = aoVoltar, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.acao_fechar))
        }
    }
}
