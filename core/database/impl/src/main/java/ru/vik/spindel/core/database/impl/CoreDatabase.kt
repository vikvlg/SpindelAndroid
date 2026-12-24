package ru.vik.spindel.core.database.impl

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.vik.spindel.core.database.api.StorageScheme
import ru.vik.spindel.core.database.impl.model.BrewDto
import ru.vik.spindel.core.database.impl.model.DeviceDto
import ru.vik.spindel.core.database.impl.model.MetricDto

@Database(
    version = CoreDatabase.DATABASE_VERSION,
    entities = [
        BrewDto::class,
        DeviceDto::class,
        MetricDto::class,
    ],
    exportSchema = true
)
@TypeConverters(Converters::class)
internal abstract class CoreDatabase : RoomDatabase() {
    companion object {
        const val DATABASE_VERSION = 4
    }

    abstract fun getBrewDao(): BrewDao
    abstract fun getDeviceDao(): DeviceDao
    abstract fun getMetricDao(): MetricDao
}

/**
 * Создаёт базу данных по строке подключения.
 *
 * Формат: `<схема>:<параметры>`, например "room:brews.db".
 * При неизвестной схеме бросает [IllegalStateException] с перечнем поддерживаемых схем —
 * ошибка обнаруживается при первом создании БД, а не позже при работе с ней.
 */
internal fun createCoreDatabase(
    context: Context,
    connectionString: String,
): CoreDatabase {
    val scheme = connectionString.substringBefore(':', "")
    val params = connectionString.substringAfter(':', "")
    return when (scheme) {
        StorageScheme.ROOM -> createRoomDatabase(context, params)
        else -> throw IllegalStateException(
            "Unsupported storage scheme '$scheme' in connection string: '$connectionString'. " +
                "Supported schemes: [${StorageScheme.ROOM}]"
        )
    }
}

/** Создаёт Room- БД; имя файла берётся из параметров строки подключения. */
private fun createRoomDatabase(context: Context, dbName: String): CoreDatabase {
    val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    return Room.databaseBuilder(
        context.applicationContext,
        CoreDatabase::class.java,
        dbName
    )
        .apply {
            if (isDebuggable) {
                fallbackToDestructiveMigration(dropAllTables = true)
            }
        }
        .addMigrations(*ALL_MIGRATIONS)
        .build()
}
