package ru.vik.spindel.core.database.fake

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton
import ru.vik.spindel.core.database.api.BrewsLocalDataSource
import ru.vik.spindel.core.database.api.DevicesLocalDataSource
import ru.vik.spindel.core.database.api.MetricsLocalDataSource

@Module
@InstallIn(SingletonComponent::class)
interface FakeDatabaseModule {
    @Binds
    @Singleton
    fun bindBrewsLocalDataSource(impl: BrewsLocalDataSourceFake): BrewsLocalDataSource

    @Binds
    @Singleton
    fun bindDevicesLocalDataSource(impl: DevicesLocalDataSourceFake): DevicesLocalDataSource

    @Binds
    @Singleton
    fun bindMetricsLocalDataSource(impl: MetricsLocalDataSourceFake): MetricsLocalDataSource
}