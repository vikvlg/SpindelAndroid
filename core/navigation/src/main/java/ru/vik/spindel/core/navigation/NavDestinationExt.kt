package ru.vik.spindel.core.navigation

import androidx.navigation.NavDestination

/**
 * Проверяет, что текущий destination сформирован из [route] или является
 * дочерним экраном вложенного графа с таким маршрутом.
 *
 * Нужно для подсветки вкладок нижнего меню: фича может быть обёрнута
 * в навигационный граф (`navigation<SharedRoutes.BrewingRoot>`), тогда
 * текущий destination — вложенный экран (например, `BrewingRoutes.List`),
 * а маршрут корня находится выше по иерархии.
 */
fun NavDestination.isPartOf(route: SharedRoutes): Boolean {
    return with(NavDestination) {
        hierarchy.any { it.hasRoute(route::class) }
    }
}