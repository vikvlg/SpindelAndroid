package ru.vik.spindel.core.database.impl

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.vik.spindel.core.database.impl.model.BrewDto
import ru.vik.spindel.core.database.impl.model.DeviceDto
import ru.vik.spindel.core.database.impl.model.MetricDto

/** Конфигурация базы данных. **/
interface CoreDatabaseConfig {
    /** Имя файла базы данных. */
    val dbName: String

    /** Флаг отладочной сборки: при `true` вместо миграций схема может быть пересоздана. */
    val isDebug: Boolean
}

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

internal fun createCoreDatabase(
    context: Context,
    config: CoreDatabaseConfig
): CoreDatabase {
    return Room.databaseBuilder(
        context.applicationContext,
        CoreDatabase::class.java,
        config.dbName
    )
        .apply {
            if (config.isDebug) {
                fallbackToDestructiveMigration(dropAllTables = true)
            }
        }
        .addMigrations(*ALL_MIGRATIONS)
        .build()
}
