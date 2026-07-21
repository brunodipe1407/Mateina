package br.com.mateina.ui.ajustes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.com.mateina.R
import br.com.mateina.ui.comum.TelaProvisoria

/** T14 — Ajustes: alarmes, canais, tag NFC, biometria, export/exclusão. Chega no Sprint 4. */
@Composable
fun AjustesScreen(modifier: Modifier = Modifier) {
    TelaProvisoria(
        titulo = stringResource(R.string.aba_ajustes),
        mensagem = stringResource(R.string.ajustes_placeholder),
        modifier = modifier,
    )
}
