package br.com.mateina.ui.hoje

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.com.mateina.R
import br.com.mateina.ui.comum.TelaProvisoria

/** T2 — Hoje: estado do dia orientado à ação. Conteúdo real chega no Sprint 3. */
@Composable
fun HojeScreen(modifier: Modifier = Modifier) {
    TelaProvisoria(
        titulo = stringResource(R.string.aba_hoje),
        mensagem = stringResource(R.string.hoje_placeholder),
        detalhe = stringResource(R.string.hoje_placeholder_detalhe),
        modifier = modifier,
    )
}
