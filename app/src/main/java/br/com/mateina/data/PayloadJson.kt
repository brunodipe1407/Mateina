package br.com.mateina.data

import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Codifica/decodifica o payload do event_log como JSON de pares chave-valor. */
object PayloadJson {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializador = MapSerializer(String.serializer(), String.serializer())

    fun codificar(payload: Map<String, String>): String? =
        payload.takeIf { it.isNotEmpty() }?.let { json.encodeToString(serializador, it) }

    fun decodificar(texto: String?): Map<String, String> =
        texto?.let { json.decodeFromString(serializador, it) } ?: emptyMap()
}
