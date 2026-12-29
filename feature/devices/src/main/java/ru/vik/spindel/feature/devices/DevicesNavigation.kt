package ru.vik.spindel.feature.devices

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import kotlinx.serialization.Serializable
import ru.vik.spindel.core.navigation.SharedRoutes
import ru.vik.spindel.feature.devices.edit.DeviceEditRoute
import ru.vik.spindel.feature.devices.list.DeviceListRoute

/** Маршруты фичи устройств. */
sealed interface DevicesRoutes {
    /** Список устройств. */
    @Serializable
    object List : DevicesRoutes

    /** Редактирование устройства. */
    @Serializable
    data class Edit(val deviceId: Long) : DevicesRoutes
}

// Находится внутри модуля feature:devices
fun NavGraphBuilder.devicesGraph(navController: NavController) {
    // navigation объединяет экраны в изолированную группу
    navigation<SharedRoutes.DeviceRoot>(
        startDestination = DevicesRoutes.List::class
    ) {
        composable<DevicesRoutes.List> {
            DeviceListRoute(
                onDeviceClick = { deviceId ->
                    navController.navigateSafe(DevicesRoutes.Edit(deviceId))
                }
            )
        }

        composable<DevicesRoutes.Edit> {
            DeviceEditRoute(
                onBackClick = { navController.navigateUp() }
            )
        }
    }
}

inline fun <reified T : Any> NavController.navigateSafe(route: T) {
    // Проверяем, что текущий экран полностью активен (RESUMED)
    // Если статус STARTED или другой — значит, мы уже куда-то переходим
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route)
    }
}