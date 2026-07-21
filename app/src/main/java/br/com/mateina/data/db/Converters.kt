package br.com.mateina.data.db

import androidx.room.TypeConverter
import java.time.Instant

/** Conversores do Room. Enums usam o conversor embutido (nome como String). */
class Converters {
    @TypeConverter
    fun instantParaLong(instante: Instant?): Long? = instante?.toEpochMilli()

    @TypeConverter
    fun longParaInstant(millis: Long?): Instant? = millis?.let(Instant::ofEpochMilli)
}
