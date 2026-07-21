package br.com.mateina.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mateina.R
import br.com.mateina.data.model.TipoRotina

/** T10 — lista das rotinas configuráveis. */
@Composable
fun EditorRotinasScreen(
    aoAbrirRotina: (Long) -> Unit,
    viewModel: EditorRotinasViewModel = hiltViewModel(),
) {
    val rotinas by viewModel.rotinas.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.editor_titulo),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.editor_subtitulo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        rotinas.forEach { rotina ->
            Card(modifier = Modifier.fillMaxWidth().clickable { aoAbrirRotina(rotina.id) }) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(rotina.nome, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(
                            if (rotina.tipo == TipoRotina.MANHA) {
                                R.string.editor_rotina_da_manha
                            } else {
                                R.string.editor_rotina_da_noite
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
