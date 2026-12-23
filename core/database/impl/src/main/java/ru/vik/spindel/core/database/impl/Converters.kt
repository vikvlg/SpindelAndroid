package ru.vik.spindel.core.database.impl

import androidx.room.TypeConverter
import java.time.LocalDateTime

/** Конвертеры типов между БД и доменными моделями. */
internal class Converters {
    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? {
        return value?.let { LocalDateTime.parse(it) }
    }

    @TypeConverter
    fun fromLocalDateTime(date: LocalDateTime?): String? {
        return date?.toString()
    }
}