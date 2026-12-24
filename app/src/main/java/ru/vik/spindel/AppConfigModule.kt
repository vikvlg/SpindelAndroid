package ru.vik.spindel

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton
import ru.vik.spindel.core.database.api.StorageConfig

@Module
@InstallIn(SingletonComponent::class)
object AppConfigModule {
    @Singleton
    @Provides
    fun provideStorageConfig(): StorageConfig = object : StorageConfig {
        override val connectionString: String = BuildConfig.DATABASE_CONNECTION_STRING
    }
}