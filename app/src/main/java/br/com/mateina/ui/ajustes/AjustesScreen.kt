package br.com.mateina.ui.ajustes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.mateina.R

/** T14 — Ajustes: editor de rotinas, alarme, tag NFC e checklist de confiança. */
@Composable
fun AjustesScreen(
    aoAbrirEditor: () -> Unit,
    aoAbrirAlarme: () -> Unit,
    aoAbrirGravarTag: () -> Unit,
    aoAbrirConfianca: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.aba_ajustes),
            style = MaterialTheme.typography.headlineMedium,
        )
        ItemDeAjuste(
            titulo = stringResource(R.string.alarme_config_titulo),
            descricao = stringResource(R.string.ajustes_alarme_descricao),
            aoTocar = aoAbrirAlarme,
        )
        ItemDeAjuste(
            titulo = stringResource(R.string.editor_titulo),
            descricao = stringResource(R.string.ajustes_editor_descricao),
            aoTocar = aoAbrirEditor,
        )
        ItemDeAjuste(
            titulo = stringResource(R.string.gravar_tag_titulo),
            descricao = stringResource(R.string.ajustes_tag_descricao),
            aoTocar = aoAbrirGravarTag,
        )
        ItemDeAjuste(
            titulo = stringResource(R.string.confianca_titulo),
            descricao = stringResource(R.string.ajustes_confianca_descricao),
            aoTocar = aoAbrirConfianca,
        )
        Text(
            text = stringResource(R.string.ajustes_placeholder),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ItemDeAjuste(titulo: String, descricao: String, aoTocar: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = aoTocar)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(
                descricao,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
