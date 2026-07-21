package br.com.mateina.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable

/**
 * Gravação e leitura da tag física (seção 5.2): registro NDEF com URI própria,
 * gravada pelo app na tela "Gravar tag". A mesma tag cala o alarme e inicia a
 * rotina com o app fechado (ADR-03).
 */
object TagMateina {

    const val URI_TAG = "mateina://tag/espelho"
    private const val PREFIXO = "mateina://"

    /** A tag pertence ao app? Lê o NDEF (cache ou conexão) e confere o prefixo da URI. */
    fun ehTagDoApp(tag: Tag): Boolean = lerUri(tag)?.startsWith(PREFIXO) == true

    fun lerUri(tag: Tag): String? {
        val ndef = Ndef.get(tag) ?: return null
        val mensagem = ndef.cachedNdefMessage ?: runCatching {
            ndef.connect()
            val lida = ndef.ndefMessage
            ndef.close()
            lida
        }.getOrNull()
        val registro = mensagem?.records?.firstOrNull() ?: return null
        return runCatching { registro.toUri()?.toString() }.getOrNull()
    }

    /** Grava a URI do app na tag (formata se necessário). */
    fun gravar(tag: Tag): Result<Unit> = runCatching {
        val mensagem = NdefMessage(arrayOf(NdefRecord.createUri(URI_TAG)))
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            ndef.connect()
            check(ndef.isWritable) { "Tag protegida contra escrita." }
            ndef.writeNdefMessage(mensagem)
            ndef.close()
            return@runCatching
        }
        val formatavel = NdefFormatable.get(tag) ?: error("Tag não aceita NDEF.")
        formatavel.connect()
        formatavel.format(mensagem)
        formatavel.close()
    }
}
