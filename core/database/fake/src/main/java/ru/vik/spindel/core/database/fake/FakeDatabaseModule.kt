package ru.vik.spindel.core.database.fake

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton
import ru.vik.spindel.core.database.api.BrewLocalDataSource
import ru.vik.spindel.core.database.api.DeviceLocalDataSource
import ru.vik.spindel.core.database.api.MetricLocalDataSource

@Module
@InstallIn(SingletonComponent::class)
interface FakeDatabaseModule {
    @Binds
    @Singleton
    fun bindBrewLocalDataSource(impl: BrewLocalDataSourceFake): BrewLocalDataSource

    @Binds
    @Singleton
    fun bindDeviceLocalDataSource(impl: DeviceLocalDataSourceFake): DeviceLocalDataSource

    @Binds
    @Singleton
    fun bindMetricLocalDataSource(impl: MetricLocalDataSourceFake): MetricLocalDataSource
}