package br.com.mateina.ui.historico

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.com.mateina.R
import br.com.mateina.ui.comum.TelaProvisoria

/** T11/T12 — Histórico: calendário de 28 dias e painel de análises. Chega no Sprint 4. */
@Composable
fun HistoricoScreen(modifier: Modifier = Modifier) {
    TelaProvisoria(
        titulo = stringResource(R.string.aba_historico),
        mensagem = stringResource(R.string.historico_sem_dados),
        modifier = modifier,
    )
}
