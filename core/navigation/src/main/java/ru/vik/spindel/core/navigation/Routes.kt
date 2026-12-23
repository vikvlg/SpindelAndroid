package ru.vik.spindel.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataArray
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

/**
 * Публичные маршруты, доступные любому модулю.
 * Каждый объект — корень (входная точка) своей фичи.
 */
sealed interface SharedRoutes {

    /** Корень фичи пивоварения. */
    @Serializable
    object BrewingRoot : SharedRoutes

    /** Корень фичи устройств. */
    @Serializable
    object DeviceRoot : SharedRoutes

    /** Корень фичи сырых данных (метрики). */
    @Serializable
    object RawDataRoot : SharedRoutes
}

/** Описание вкладок нижнего меню. */
sealed class BottomTab(
    val route: SharedRoutes,
    val title: String,
    val icon: ImageVector
) {
    object BrewingTab : BottomTab(SharedRoutes.BrewingRoot, "Варки", Icons.Filled.PropaneTank)
    object DevicesTab : BottomTab(SharedRoutes.DeviceRoot, "Устройства", Icons.Filled.Devices)

    object RawDataTab : BottomTab(SharedRoutes.RawDataRoot, "Метрики", Icons.Filled.DataArray)
}

/**
 * Интерфейс для управления навигацией, который можно внедрять во ViewModel.
 */
interface AppNavigator {
    /** Переход на указанный маршрут. */
    fun navigateTo(destination: SharedRoutes)

    /** Возврат на предыдущий экран стека навигации. */
    fun navigateBack()
}