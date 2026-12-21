package ru.vik.spindel.feature.brewing

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import kotlinx.serialization.Serializable
import ru.vik.spindel.core.navigation.SharedRoutes
import ru.vik.spindel.feature.brewing.chart.BrewChartScreen
import ru.vik.spindel.feature.brewing.details.BrewDetailsRoute
import ru.vik.spindel.feature.brewing.list.BrewListRoute


sealed interface BrewingRoutes {
    @Serializable object List : BrewingRoutes

    @Serializable data class Details(val brewId: Long) : BrewingRoutes

    @Serializable data class Chart(val brewId: Long) : BrewingRoutes
}

// Находится внутри модуля :features:brewing
fun NavGraphBuilder.brewingGraph(navController: NavController) {
    // navigation объединяет экраны в изолированную группу
    navigation<SharedRoutes.BrewingRoot>(
        startDestination = BrewingRoutes.List::class
    ) {
        composable<BrewingRoutes.List> {
            BrewListRoute(
                onChartClick = { brewId ->
                    navController.navigateSafe(BrewingRoutes.Chart(brewId))
                },
                onDetailsClick = { brewId ->
                    navController.navigateSafe(BrewingRoutes.Details(brewId))
                }
            )
        }

        composable<BrewingRoutes.Details> {
            BrewDetailsRoute(
                onChartClick = { brewId ->
                    navController.navigateSafe(BrewingRoutes.Chart(brewId))
                },
            )
        }

        composable<BrewingRoutes.Chart> {
            BrewChartScreen()
        }
    }
}

fun NavController.navigateSafe(route: Any) {
    // Проверяем, что текущий экран полностью активен (RESUMED)
    // Если статус STARTED или другой — значит, мы уже куда-то переходим
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route)
    }
}