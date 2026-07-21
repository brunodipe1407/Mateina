package br.com.mateina.ui.nfc

import android.app.Activity
import android.nfc.NfcAdapter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mateina.R
import br.com.mateina.nfc.TagMateina
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class GravarTagViewModel @Inject constructor() : ViewModel() {

    enum class EstadoGravacao { AGUARDANDO, SUCESSO, ERRO, SEM_NFC }

    private val _estado = MutableStateFlow(EstadoGravacao.AGUARDANDO)
    val estado: StateFlow<EstadoGravacao> = _estado.asStateFlow()

    fun aoTagDetectada(tag: android.nfc.Tag) {
        _estado.value = if (TagMateina.gravar(tag).isSuccess) {
            EstadoGravacao.SUCESSO
        } else {
            EstadoGravacao.ERRO
        }
    }

    fun marcarSemNfc() {
        _estado.value = EstadoGravacao.SEM_NFC
    }
}

/**
 * Gravação da tag NTAG213 (seção 5.2): registro NDEF com a URI do app.
 * A mesma tag cala o alarme e abre a rotina com o app fechado (ADR-03).
 */
@Composable
fun GravarTagScreen(
    aoVoltar: () -> Unit,
    viewModel: GravarTagViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    DisposableEffect(contexto) {
        val activity = contexto as? Activity
        val adaptador = activity?.let { NfcAdapter.getDefaultAdapter(it) }
        if (adaptador == null) {
            viewModel.marcarSemNfc()
            onDispose { }
        } else {
            adaptador.enableReaderMode(
                activity,
                { tag -> viewModel.aoTagDetectada(tag) },
                NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V,
                null,
            )
            onDispose { adaptador.disableReaderMode(activity) }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.gravar_tag_titulo),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(
                when (estado) {
                    GravarTagViewModel.EstadoGravacao.AGUARDANDO -> R.string.gravar_tag_aguardando
                    GravarTagViewModel.EstadoGravacao.SUCESSO -> R.string.gravar_tag_sucesso
                    GravarTagViewModel.EstadoGravacao.ERRO -> R.string.gravar_tag_erro
                    GravarTagViewModel.EstadoGravacao.SEM_NFC -> R.string.gravar_tag_sem_nfc
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(onClick = aoVoltar) { Text(stringResource(R.string.acao_voltar)) }
    }
}
