package br.com.mateina.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mateina.R
import br.com.mateina.data.db.entity.StepTemplateEntity
import br.com.mateina.data.model.TipoPasso

/** T10 — passos de uma rotina: reordenar (setas), editar, adicionar, remover. */
@Composable
fun EditorPassosScreen(
    aoVoltar: () -> Unit,
    viewModel: EditorPassosViewModel = hiltViewModel(),
) {
    val passos by viewModel.passos.collectAsStateWithLifecycle()
    val nome by viewModel.nomeDaRotina.collectAsStateWithLifecycle()

    var passoEmEdicao by remember { mutableStateOf<StepTemplateEntity?>(null) }
    var criandoNovo by remember { mutableStateOf(false) }
    var passoParaRemover by remember { mutableStateOf<StepTemplateEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { criandoNovo = true }) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.editor_adicionar_passo))
            }
        },
    ) { recuo ->
        Column(Modifier.fillMaxSize().padding(recuo).padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = aoVoltar) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.acao_voltar),
                    )
                }
                Text(nome, style = MaterialTheme.typography.headlineSmall)
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(passos, key = { it.id }) { passo ->
                    CartaoDePasso(
                        passo = passo,
                        aoSubir = { viewModel.mover(passo, paraCima = true) },
                        aoDescer = { viewModel.mover(passo, paraCima = false) },
                        aoEditar = { passoEmEdicao = passo },
                        aoRemover = { passoParaRemover = passo },
                    )
                }
            }
        }
    }

    passoEmEdicao?.let { passo ->
        DialogoDePasso(
            passoInicial = passo,
            aoConfirmar = { titulo, tipo, duracaoSeg, metaSeg, minima ->
                viewModel.salvar(
                    passo.copy(
                        titulo = titulo,
                        tipoPasso = tipo,
                        duracaoEstimadaSeg = duracaoSeg,
                        metaMinimaSeg = metaSeg,
                        textoVersaoMinima = minima,
                    ),
                )
                passoEmEdicao = null
            },
            aoFechar = { passoEmEdicao = null },
        )
    }

    if (criandoNovo) {
        DialogoDePasso(
            passoInicial = null,
            aoConfirmar = { titulo, tipo, duracaoSeg, metaSeg, minima ->
                viewModel.adicionar(titulo, tipo, duracaoSeg, metaSeg, minima)
                criandoNovo = false
            },
            aoFechar = { criandoNovo = false },
        )
    }

    passoParaRemover?.let { passo ->
        AlertDialog(
            onDismissRequest = { passoParaRemover = null },
            title = { Text(stringResource(R.string.editor_remover_titulo)) },
            text = { Text(passo.titulo) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.remover(passo)
                        passoParaRemover = null
                    },
                ) { Text(stringResource(R.string.acao_remover)) }
            },
            dismissButton = {
                TextButton(onClick = { passoParaRemover = null }) {
                    Text(stringResource(R.string.acao_cancelar))
                }
            },
        )
    }
}

@Composable
private fun CartaoDePasso(
    passo: StepTemplateEntity,
    aoSubir: () -> Unit,
    aoDescer: () -> Unit,
    aoEditar: () -> Unit,
    aoRemover: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(passo.titulo, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(
                        R.string.editor_legenda_passo,
                        maxOf(1, passo.duracaoEstimadaSeg / 60),
                        rotuloDoTipo(passo.tipoPasso),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = aoSubir) {
                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = stringResource(R.string.editor_mover_para_cima))
            }
            IconButton(onClick = aoDescer) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = stringResource(R.string.editor_mover_para_baixo))
            }
            IconButton(onClick = aoEditar) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.acao_editar))
            }
            IconButton(onClick = aoRemover) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.acao_remover))
            }
        }
    }
}

@Composable
private fun rotuloDoTipo(tipo: TipoPasso): String = stringResource(
    when (tipo) {
        TipoPasso.SIMPLES -> R.string.tipo_passo_simples
        TipoPasso.TIMER -> R.string.tipo_passo_timer
        TipoPasso.CHECKLIST_SAIDA -> R.string.tipo_passo_checklist
        TipoPasso.CONTEXTO -> R.string.tipo_passo_contexto
    },
)

@Composable
private fun DialogoDePasso(
    passoInicial: StepTemplateEntity?,
    aoConfirmar: (
        titulo: String,
        tipo: TipoPasso,
        duracaoEstimadaSeg: Int,
        metaMinimaSeg: Int?,
        textoVersaoMinima: String?,
    ) -> Unit,
    aoFechar: () -> Unit,
) {
    var titulo by remember { mutableStateOf(passoInicial?.titulo.orEmpty()) }
    var tipo by remember { mutableStateOf(passoInicial?.tipoPasso ?: TipoPasso.SIMPLES) }
    var duracaoMin by remember {
        mutableStateOf(((passoInicial?.duracaoEstimadaSeg ?: 120) / 60).coerceAtLeast(1).toString())
    }
    var metaMin by remember {
        mutableStateOf(((passoInicial?.metaMinimaSeg ?: 180) / 60).coerceAtLeast(1).toString())
    }
    var textoMinima by remember { mutableStateOf(passoInicial?.textoVersaoMinima.orEmpty()) }

    AlertDialog(
        onDismissRequest = aoFechar,
        title = {
            Text(
                stringResource(
                    if (passoInicial == null) R.string.editor_novo_passo else R.string.editor_editar_passo,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text(stringResource(R.string.editor_campo_titulo)) },
                    supportingText = { Text(stringResource(R.string.editor_dica_verbo)) },
                    singleLine = true,
                )
                // Tipos editáveis na v1 (CONTEXTO chega na v2).
                listOf(TipoPasso.SIMPLES, TipoPasso.TIMER, TipoPasso.CHECKLIST_SAIDA).forEach { opcao ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = tipo == opcao, onClick = { tipo = opcao })
                        Text(rotuloDoTipo(opcao))
                    }
                }
                OutlinedTextField(
                    value = duracaoMin,
                    onValueChange = { duracaoMin = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.editor_campo_duracao)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                if (tipo == TipoPasso.TIMER) {
                    OutlinedTextField(
                        value = metaMin,
                        onValueChange = { metaMin = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.editor_campo_meta)) },
                        supportingText = { Text(stringResource(R.string.editor_dica_meta)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    value = textoMinima,
                    onValueChange = { textoMinima = it },
                    label = { Text(stringResource(R.string.editor_campo_minima)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val duracaoSeg = (duracaoMin.toIntOrNull() ?: 0) * 60
                    if (titulo.isBlank() || duracaoSeg <= 0) return@TextButton
                    val metaSeg = if (tipo == TipoPasso.TIMER) {
                        ((metaMin.toIntOrNull() ?: 3).coerceAtLeast(1)) * 60
                    } else {
                        null
                    }
                    aoConfirmar(
                        titulo.trim(),
                        tipo,
                        duracaoSeg,
                        metaSeg,
                        textoMinima.trim().ifEmpty { null },
                    )
                },
            ) { Text(stringResource(R.string.acao_salvar)) }
        },
        dismissButton = {
            TextButton(onClick = aoFechar) { Text(stringResource(R.string.acao_cancelar)) }
        },
    )
}
