package ru.vik.spindel.core.network.fake

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.vik.spindel.core.network.api.BrewsRemoteDataSource
import ru.vik.spindel.core.network.api.DevicesRemoteDataSource
import ru.vik.spindel.core.network.api.MetricsRemoteDataSource
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface FakeNetworkModule {
    @Binds
    @Singleton
    fun bindBrewsRemoteDataSource(impl: BrewsRemoteDataSourceFake): BrewsRemoteDataSource

    @Binds
    @Singleton
    fun bindDevicesRemoteDataSource(impl: DevicesRemoteDataSourceFake): DevicesRemoteDataSource

    @Binds
    @Singleton
    fun bindMetricsRemoteDataSource(impl: MetricsRemoteDataSourceFake): MetricsRemoteDataSource
}