package ru.vik.spindel

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.vik.spindel.core.navigation.AppNavigator

@Module
@InstallIn(SingletonComponent::class)
object NavigationModule {
    @Provides
    fun provideAppNavigator(navigator: ComposeAppNavigator): AppNavigator = navigator
}